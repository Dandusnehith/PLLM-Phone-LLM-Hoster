/**
 * PLLM llama.cpp JNI Bridge
 * Provides native interface between Kotlin and llama.cpp
 */

#include <jni.h>
#include <string>
#include <vector>
#include <mutex>
#include <memory>
#include <android/log.h>
#include <llama.h>
#include <llama-vocab.h>

#define LOG_TAG "PLLM_Inference"
#define LOGD(...) __android_log_print(ANDROID_LOG_DEBUG, LOG_TAG, __VA_ARGS__)
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, LOG_TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)

// Global state
static std::mutex g_mutex;
static llama_model* g_model = nullptr;
static llama_context* g_context = nullptr;
static llama_vocab* g_vocab = nullptr;
static bool g_is_generating = false;
static bool g_cancel_generation = false;
static int g_n_threads = 4;
static int g_n_gpu_layers = 0;
static int g_context_length = 4096;
static int g_batch_size = 512;

// Generation callback
static JavaVM* g_jvm = nullptr;
static jobject g_stream_callback = nullptr;
static jmethodID g_on_token_method = nullptr;
static jmethodID g_on_complete_method = nullptr;
static jmethodID g_on_error_method = nullptr;

// Performance tracking
static int64_t g_tokens_generated = 0;
static int64_t g_generation_start_time = 0;
static int64_t g_prompt_tokens = 0;

// Memory stats
static size_t g_model_size = 0;
static size_t g_kv_cache_size = 0;
static size_t g_context_size = 0;
static size_t g_peak_memory = 0;

extern "C" {

JNIEXPORT jint JNICALL JNI_OnLoad(JavaVM* vm, void* reserved) {
    g_jvm = vm;
    return JNI_VERSION_1_6;
}

JNIEXPORT void JNICALL JNI_OnUnload(JavaVM* vm, void* reserved) {
    std::lock_guard<std::mutex> lock(g_mutex);
    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    if (g_vocab) {
        llama_vocab_free(g_vocab);
        g_vocab = nullptr;
    }
    if (g_stream_callback) {
        JNIEnv* env;
        vm->GetEnv((void**)&env, JNI_VERSION_1_6);
        env->DeleteGlobalRef(g_stream_callback);
        g_stream_callback = nullptr;
    }
}

// Initialize llama.cpp backend
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeInit(JNIEnv* env, jobject thiz) {
    LOGI("Initializing llama.cpp backend");

    // Initialize llama backend
    llama_backend_init();

    // Set default parameters
    g_n_threads = std::thread::hardware_concurrency();
    if (g_n_threads > 8) g_n_threads = 8;

    LOGI("llama.cpp initialized with %d threads", g_n_threads);
    return 0;
}

// Load model
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeLoadModel(
    JNIEnv* env, jobject thiz,
    jstring path,
    jint context_length,
    jint thread_count,
    jint gpu_layers,
    jboolean use_mlock,
    jboolean use_mmap,
    jint batch_size,
    jfloat rope_freq_base,
    jfloat rope_freq_scale
) {
    std::lock_guard<std::mutex> lock(g_mutex);

    const char* model_path = env->GetStringUTFChars(path, nullptr);
    LOGI("Loading model: %s", model_path);

    // Clean up existing model
    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    if (g_vocab) {
        llama_vocab_free(g_vocab);
        g_vocab = nullptr;
    }

    // Model parameters
    llama_model_params model_params = llama_model_default_params();
    model_params.n_gpu_layers = gpu_layers;
    model_params.use_mlock = use_mlock;
    model_params.use_mmap = use_mmap;
    model_params.vocab_only = false;

    // Load model
    g_model = llama_model_load_from_file(model_path, model_params);
    env->ReleaseStringUTFChars(path, model_path);

    if (!g_model) {
        LOGE("Failed to load model from %s", model_path);
        return -1;
    }

    // Get model size
    g_model_size = llama_model_size(g_model);
    LOGI("Model loaded, size: %zu bytes", g_model_size);

    // Get vocab
    g_vocab = llama_model_get_vocab(g_model);
    if (!g_vocab) {
        LOGE("Failed to get vocab");
        llama_model_free(g_model);
        g_model = nullptr;
        return -2;
    }

    // Context parameters
    llama_context_params ctx_params = llama_context_default_params();
    ctx_params.n_ctx = context_length;
    ctx_params.n_batch = batch_size;
    ctx_params.n_threads = thread_count;
    ctx_params.n_threads_batch = thread_count;
    ctx_params.rope_freq_base = rope_freq_base;
    ctx_params.rope_freq_scale = rope_freq_scale;
    ctx_params.offload_kqv = true;
    ctx_params.flash_attn = true;

    g_context = llama_init_from_model(g_model, ctx_params);
    if (!g_context) {
        LOGE("Failed to create context");
        llama_model_free(g_model);
        g_model = nullptr;
        llama_vocab_free(g_vocab);
        g_vocab = nullptr;
        return -3;
    }

    g_context_length = context_length;
    g_n_threads = thread_count;
    g_n_gpu_layers = gpu_layers;
    g_batch_size = batch_size;

    // Estimate KV cache size
    int n_layer = llama_model_n_layer(g_model);
    int n_embd = llama_model_n_embd(g_model);
    g_kv_cache_size = 2 * n_layer * g_context_length * n_embd * sizeof(float);
    g_context_size = g_context_length * n_embd * sizeof(float);

    LOGI("Context created: n_ctx=%d, n_batch=%d, threads=%d, gpu_layers=%d",
         context_length, batch_size, thread_count, gpu_layers);
    LOGI("Estimated KV cache: %.2f MB", g_kv_cache_size / (1024.0 * 1024.0));

    return 0;
}

// Unload model
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeUnloadModel(JNIEnv* env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_mutex);

    LOGI("Unloading model");

    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    if (g_vocab) {
        llama_vocab_free(g_vocab);
        g_vocab = nullptr;
    }

    g_model_size = 0;
    g_kv_cache_size = 0;
    g_context_size = 0;
    g_peak_memory = 0;

    return 0;
}

// Generate (non-streaming)
JNIEXPORT jstring JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeGenerate(
    JNIEnv* env, jobject thiz,
    jstring prompt,
    jint max_tokens,
    jfloat temperature,
    jfloat top_p,
    jint top_k,
    jfloat repeat_penalty,
    jlong seed,
    jobjectArray stop_sequences
) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (!g_context) {
        LOGE("No model loaded");
        return env->NewStringUTF("");
    }

    const char* prompt_str = env->GetStringUTFChars(prompt, nullptr);

    // Parse stop sequences
    std::vector<std::string> stop_words;
    if (stop_sequences) {
        jsize len = env->GetArrayLength(stop_sequences);
        for (jsize i = 0; i < len; i++) {
            jstring stop_str = (jstring)env->GetObjectArrayElement(stop_sequences, i);
            const char* stop_cstr = env->GetStringUTFChars(stop_str, nullptr);
            stop_words.push_back(stop_cstr);
            env->ReleaseStringUTFChars(stop_str, stop_cstr);
        }
    }

    // Tokenize prompt
    std::vector<llama_token> tokens(llama_n_ctx(g_context));
    int n_tokens = llama_tokenize(g_vocab, prompt_str, strlen(prompt_str), tokens.data(), tokens.size(), true, true);
    env->ReleaseStringUTFChars(prompt, prompt_str);

    if (n_tokens < 0) {
        LOGE("Failed to tokenize prompt");
        return env->NewStringUTF("");
    }

    tokens.resize(n_tokens);
    g_prompt_tokens = n_tokens;
    g_tokens_generated = 0;
    g_generation_start_time = llama_time_us();
    g_is_generating = true;
    g_cancel_generation = false;

    // Sampling parameters
    llama_sampling_params sparams = llama_sampling_default_params();
    sparams.temp = temperature;
    sparams.top_p = top_p;
    sparams.top_k = top_k;
    sparams.penalty_repeat = repeat_penalty;
    sparams.seed = seed == -1 ? (uint32_t)time(nullptr) : (uint32_t)seed;

    // Create sampler
    llama_sampler* sampler = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(top_k));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(top_p, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(temperature));
    llama_sampler_chain_add(sampler, llama_sampler_init_penalties(repeat_penalty, 0.0f, 0.0f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(seed == -1 ? (uint32_t)time(nullptr) : (uint32_t)seed));

    // Process prompt
    llama_batch batch = llama_batch_get_one(tokens.data(), n_tokens);
    if (llama_decode(g_context, batch) != 0) {
        LOGE("Failed to process prompt");
        llama_sampler_free(sampler);
        g_is_generating = false;
        return env->NewStringUTF("");
    }

    // Generate tokens
    std::string result;
    for (int i = 0; i < max_tokens && !g_cancel_generation; i++) {
        llama_token token = llama_sampler_sample(sampler, g_context, -1);
        if (llama_vocab_is_eog(g_vocab, token)) {
            break;
        }

        // Check stop sequences
        char token_str[256];
        int len = llama_token_to_piece(g_vocab, token, token_str, sizeof(token_str), 0, true);
        if (len > 0) {
            token_str[len] = '\0';
            result += token_str;

            // Check stop words
            bool should_stop = false;
            for (const auto& stop : stop_words) {
                if (result.find(stop) != std::string::npos) {
                    should_stop = true;
                    break;
                }
            }
            if (should_stop) break;
        }

        g_tokens_generated++;

        // Next iteration
        llama_batch next_batch = llama_batch_get_one(&token, 1);
        if (llama_decode(g_context, next_batch) != 0) {
            break;
        }

        llama_sampler_accept(sampler, token, true);
    }

    llama_sampler_free(sampler);
    g_is_generating = false;

    return env->NewStringUTF(result.c_str());
}

// Stream callback helper class
class StreamCallbackHandler {
public:
    StreamCallbackHandler(JNIEnv* env, jobject callback) {
        jclass cls = env->GetObjectClass(callback);
        onTokenMethod = env->GetMethodID(cls, "onToken", "(Ljava/lang/String;)V");
        onCompleteMethod = env->GetMethodID(cls, "onComplete", "(Ljava/lang/String;)V");
        onErrorMethod = env->GetMethodID(cls, "onError", "(Ljava/lang/String;)V");
        globalCallback = env->NewGlobalRef(callback);
        this->env = env;
    }

    ~StreamCallbackHandler() {
        if (globalCallback) {
            env->DeleteGlobalRef(globalCallback);
        }
    }

    void onToken(const char* token) {
        JNIEnv* currentEnv;
        g_jvm->AttachCurrentThread(&currentEnv, nullptr);
        jstring jToken = currentEnv->NewStringUTF(token);
        currentEnv->CallVoidMethod(globalCallback, onTokenMethod, jToken);
        currentEnv->DeleteLocalRef(jToken);
        g_jvm->DetachCurrentThread();
    }

    void onComplete(const char* result) {
        JNIEnv* currentEnv;
        g_jvm->AttachCurrentThread(&currentEnv, nullptr);
        jstring jResult = currentEnv->NewStringUTF(result);
        currentEnv->CallVoidMethod(globalCallback, onCompleteMethod, jResult);
        currentEnv->DeleteLocalRef(jResult);
        g_jvm->DetachCurrentThread();
    }

    void onError(const char* error) {
        JNIEnv* currentEnv;
        g_jvm->AttachCurrentThread(&currentEnv, nullptr);
        jstring jError = currentEnv->NewStringUTF(error);
        currentEnv->CallVoidMethod(globalCallback, onErrorMethod, jError);
        currentEnv->DeleteLocalRef(jError);
        g_jvm->DetachCurrentThread();
    }

private:
    JNIEnv* env;
    jobject globalCallback;
    jmethodID onTokenMethod;
    jmethodID onCompleteMethod;
    jmethodID onErrorMethod;
};

// Generate with streaming callback
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeGenerateStream(
    JNIEnv* env, jobject thiz,
    jstring prompt,
    jint max_tokens,
    jfloat temperature,
    jfloat top_p,
    jint top_k,
    jfloat repeat_penalty,
    jlong seed,
    jobjectArray stop_sequences,
    jobject callback
) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (!g_context) {
        LOGE("No model loaded");
        return -1;
    }

    const char* prompt_str = env->GetStringUTFChars(prompt, nullptr);

    // Parse stop sequences
    std::vector<std::string> stop_words;
    if (stop_sequences) {
        jsize len = env->GetArrayLength(stop_sequences);
        for (jsize i = 0; i < len; i++) {
            jstring stop_str = (jstring)env->GetObjectArrayElement(stop_sequences, i);
            const char* stop_cstr = env->GetStringUTFChars(stop_str, nullptr);
            stop_words.push_back(stop_cstr);
            env->ReleaseStringUTFChars(stop_str, stop_cstr);
        }
    }

    // Create callback handler
    StreamCallbackHandler handler(env, callback);

    // Tokenize prompt
    std::vector<llama_token> tokens(llama_n_ctx(g_context));
    int n_tokens = llama_tokenize(g_vocab, prompt_str, strlen(prompt_str), tokens.data(), tokens.size(), true, true);
    env->ReleaseStringUTFChars(prompt, prompt_str);

    if (n_tokens < 0) {
        LOGE("Failed to tokenize prompt");
        handler.onError("Failed to tokenize prompt");
        return -2;
    }

    tokens.resize(n_tokens);
    g_prompt_tokens = n_tokens;
    g_tokens_generated = 0;
    g_generation_start_time = llama_time_us();
    g_is_generating = true;
    g_cancel_generation = false;

    // Sampling parameters
    llama_sampling_params sparams = llama_sampling_default_params();
    sparams.temp = temperature;
    sparams.top_p = top_p;
    sparams.top_k = top_k;
    sparams.penalty_repeat = repeat_penalty;
    sparams.seed = seed == -1 ? (uint32_t)time(nullptr) : (uint32_t)seed;

    llama_sampler* sampler = llama_sampler_chain_init(sparams);
    llama_sampler_chain_add(sampler, llama_sampler_init_top_k(top_k));
    llama_sampler_chain_add(sampler, llama_sampler_init_top_p(top_p, 1));
    llama_sampler_chain_add(sampler, llama_sampler_init_temp(temperature));
    llama_sampler_chain_add(sampler, llama_sampler_init_penalties(repeat_penalty, 0.0f, 0.0f));
    llama_sampler_chain_add(sampler, llama_sampler_init_dist(seed == -1 ? (uint32_t)time(nullptr) : (uint32_t)seed));

    // Process prompt
    llama_batch batch = llama_batch_get_one(tokens.data(), n_tokens);
    if (llama_decode(g_context, batch) != 0) {
        LOGE("Failed to process prompt");
        handler.onError("Failed to process prompt");
        llama_sampler_free(sampler);
        g_is_generating = false;
        return -3;
    }

    // Generate tokens with streaming
    std::string full_result;
    for (int i = 0; i < max_tokens && !g_cancel_generation; i++) {
        llama_token token = llama_sampler_sample(sampler, g_context, -1);
        if (llama_vocab_is_eog(g_vocab, token)) {
            break;
        }

        char token_str[256];
        int len = llama_token_to_piece(g_vocab, token, token_str, sizeof(token_str), 0, true);
        if (len > 0) {
            token_str[len] = '\0';
            full_result += token_str;
            handler.onToken(token_str);

            // Check stop words
            bool should_stop = false;
            for (const auto& stop : stop_words) {
                if (full_result.find(stop) != std::string::npos) {
                    should_stop = true;
                    break;
                }
            }
            if (should_stop) break;
        }

        g_tokens_generated++;

        llama_batch next_batch = llama_batch_get_one(&token, 1);
        if (llama_decode(g_context, next_batch) != 0) {
            break;
        }

        llama_sampler_accept(sampler, token, true);
    }

    llama_sampler_free(sampler);
    g_is_generating = false;

    handler.onComplete(full_result.c_str());
    return 0;
}

// Cancel generation
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeCancelGeneration(JNIEnv* env, jobject thiz) {
    g_cancel_generation = true;
    return 0;
}

// Tokenize
JNIEXPORT jintArray JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeTokenize(JNIEnv* env, jobject thiz, jstring text) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (!g_vocab) {
        return env->NewIntArray(0);
    }

    const char* text_str = env->GetStringUTFChars(text, nullptr);

    std::vector<llama_token> tokens(1024);
    int n_tokens = llama_tokenize(g_vocab, text_str, strlen(text_str), tokens.data(), tokens.size(), true, true);
    env->ReleaseStringUTFChars(text, text_str);

    if (n_tokens < 0) {
        return env->NewIntArray(0);
    }

    tokens.resize(n_tokens);
    jintArray result = env->NewIntArray(n_tokens);
    env->SetIntArrayRegion(result, 0, n_tokens, reinterpret_cast<jint*>(tokens.data()));
    return result;
}

// Detokenize
JNIEXPORT jstring JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeDetokenize(JNIEnv* env, jobject thiz, jintArray tokens) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (!g_vocab) {
        return env->NewStringUTF("");
    }

    jsize len = env->GetArrayLength(tokens);
    jint* token_array = env->GetIntArrayElements(tokens, nullptr);

    std::string result;
    result.reserve(len * 4);

    for (jsize i = 0; i < len; i++) {
        char token_str[256];
        int token_len = llama_token_to_piece(g_vocab, token_array[i], token_str, sizeof(token_str), 0, true);
        if (token_len > 0) {
            result.append(token_str, token_len);
        }
    }

    env->ReleaseIntArrayElements(tokens, token_array, JNI_ABORT);
    return env->NewStringUTF(result.c_str());
}

// Get memory usage
JNIEXPORT jlongArray JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeGetMemoryUsage(JNIEnv* env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_mutex);

    jlongArray result = env->NewLongArray(6);
    jlong usage[6] = {
        (jlong)g_model_size,
        (jlong)g_kv_cache_size,
        (jlong)g_context_size,
        (jlong)(g_model_size + g_kv_cache_size + g_context_size),
        (jlong)0, // Available - would need system call
        (jlong)g_peak_memory
    };
    env->SetLongArrayRegion(result, 0, 6, usage);
    return result;
}

// Get model info
JNIEXPORT jstring JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeGetModelInfo(JNIEnv* env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (!g_model) {
        return env->NewStringUTF("{}");
    }

    // Build JSON info
    std::string json = "{";
    json += "\"n_layer\":" + std::to_string(llama_model_n_layer(g_model)) + ",";
    json += "\"n_embd\":" + std::to_string(llama_model_n_embd(g_model)) + ",";
    json += "\"n_head\":" + std::to_string(llama_model_n_head(g_model)) + ",";
    json += "\"n_vocab\":" + std::to_string(llama_model_n_vocab(g_model)) + ",";
    json += "\"context_length\":" + std::to_string(g_context_length) + ",";
    json += "\"model_size\":" + std::to_string(g_model_size);
    json += "}";

    return env->NewStringUTF(json.c_str());
}

// Warm up
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeWarmUp(JNIEnv* env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (!g_context) {
        return -1;
    }

    // Run a dummy forward pass to warm up
    std::vector<llama_token> tokens = { llama_token_bos(g_vocab) };
    llama_batch batch = llama_batch_get_one(tokens.data(), 1);
    llama_decode(g_context, batch);

    return 0;
}

// Shutdown
JNIEXPORT jint JNICALL
Java_com_dsdexdev_pllm_inference_llama_LlamaCppEngine_nativeShutdown(JNIEnv* env, jobject thiz) {
    std::lock_guard<std::mutex> lock(g_mutex);

    if (g_context) {
        llama_free(g_context);
        g_context = nullptr;
    }
    if (g_model) {
        llama_model_free(g_model);
        g_model = nullptr;
    }
    if (g_vocab) {
        llama_vocab_free(g_vocab);
        g_vocab = nullptr;
    }

    llama_backend_free();
    return 0;
}

} // extern "C"