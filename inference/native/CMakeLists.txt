cmake_minimum_required(VERSION 3.22.1)
project(pllm_inference LANGUAGES C CXX)

# Set C++ standard
set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

# Build configuration
set(CMAKE_BUILD_TYPE Release)
set(CMAKE_CXX_FLAGS_RELEASE "${CMAKE_CXX_FLAGS_RELEASE} -O3 -DNDEBUG -ffast-math")

# Android specific
if(ANDROID)
    set(CMAKE_ANDROID_STL c++_shared)
    set(CMAKE_POSITION_INDEPENDENT_CODE ON)
endif()

# llama.cpp source directory (expected to be cloned as submodule or copied)
set(LLAMA_CPP_SOURCE_DIR ${CMAKE_SOURCE_DIR}/../../third_party/llama.cpp)

# If llama.cpp not found locally, try to find it
if(NOT EXISTS ${LLAMA_CPP_SOURCE_DIR}/CMakeLists.txt)
    message(WARNING "llama.cpp not found at ${LLAMA_CPP_SOURCE_DIR}")
    message(WARNING "Please clone llama.cpp as a git submodule:")
    message(WARNING "  git submodule add https://github.com/ggml-org/llama.cpp third_party/llama.cpp")
    message(WARNING "  git submodule update --init --recursive")
endif()

# Include llama.cpp
if(EXISTS ${LLAMA_CPP_SOURCE_DIR}/CMakeLists.txt)
    add_subdirectory(${LLAMA_CPP_SOURCE_DIR} llama_build)
    set(LLAMA_LIBRARIES llama ggml ggml-base ggml-cpu ggml-metal ggml-cuda ggml-vulkan ggml-opencl ggml-blas ggml-mpi)
else()
    message(FATAL_ERROR "llama.cpp not found. Please initialize submodules.")
endif()

# PLLM Native Library
add_library(pllm_inference SHARED
    src/main/cpp/llama_bridge.cpp
    src/main/cpp/inference_engine.cpp
    src/main/cpp/tokenizer.cpp
    src/main/cpp/memory_manager.cpp
    src/main/cpp/jni_utils.cpp
)

# Include directories
target_include_directories(pllm_inference PRIVATE
    ${CMAKE_SOURCE_DIR}/src/main/cpp
    ${LLAMA_CPP_SOURCE_DIR}
    ${LLAMA_CPP_SOURCE_DIR}/include
    ${LLAMA_CPP_SOURCE_DIR}/ggml/include
    ${LLAMA_CPP_SOURCE_DIR}/ggml/src
)

# Link libraries
target_link_libraries(pllm_inference PRIVATE
    ${LLAMA_LIBRARIES}
    android
    log
    dl
    m
)

# Compile options
target_compile_options(pllm_inference PRIVATE
    -Wall
    -Wextra
    -Wno-unused-parameter
    -Wno-sign-compare
    -DGGML_USE_LLAMAFILE
)

# Android NDK specific
if(ANDROID)
    target_compile_options(pllm_inference PRIVATE
        -DANDROID
        -D__ANDROID__
    )
    # ARM NEON optimizations
    if(CMAKE_ANDROID_ARCH_ABI STREQUAL "arm64-v8a")
        target_compile_options(pllm_inference PRIVATE -DGGML_USE_NEON -DGGML_USE_NEON_DOT)
    elseif(CMAKE_ANDROID_ARCH_ABI STREQUAL "armeabi-v7a")
        target_compile_options(pllm_inference PRIVATE -DGGML_USE_NEON)
    endif()
endif()

# Installation
install(TARGETS pllm_inference
    LIBRARY DESTINATION ${CMAKE_INSTALL_LIBDIR}
)