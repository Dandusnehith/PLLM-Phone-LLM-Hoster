// PLLM GitHub Pages - Main JavaScript

(function() {
  'use strict';

  // Mobile navigation toggle
  const navToggle = document.querySelector('.nav-toggle');
  const navMenu = document.querySelector('.nav-menu');

  if (navToggle && navMenu) {
    navToggle.addEventListener('click', function() {
      const isExpanded = navMenu.classList.toggle('is-open');
      navToggle.setAttribute('aria-expanded', isExpanded);
    });

    // Close menu when clicking a link
    navMenu.querySelectorAll('a').forEach(function(link) {
      link.addEventListener('click', function() {
        navMenu.classList.remove('is-open');
        navToggle.setAttribute('aria-expanded', 'false');
      });
    });
  }

  // Smooth scroll for anchor links
  document.querySelectorAll('a[href^="#"]').forEach(function(anchor) {
    anchor.addEventListener('click', function(e) {
      const target = document.querySelector(this.getAttribute('href'));
      if (target) {
        e.preventDefault();
        target.scrollIntoView({ behavior: 'smooth', block: 'start' });
      }
    });
  });

  // Copy code blocks to clipboard
  document.querySelectorAll('pre code').forEach(function(block) {
    const button = document.createElement('button');
    button.className = 'copy-btn';
    button.textContent = 'Copy';
    button.setAttribute('aria-label', 'Copy code to clipboard');
    button.style.cssText = 'position:absolute;top:0.5rem;right:0.5rem;padding:0.25rem 0.5rem;font-size:0.75rem;border:none;border-radius:0.25rem;background:rgba(255,255,255,0.1);color:var(--text-primary);cursor:pointer;opacity:0;transition:opacity 0.2s;';

    const pre = block.parentNode;
    pre.style.position = 'relative';
    pre.appendChild(button);

    pre.addEventListener('mouseenter', function() { button.style.opacity = '1'; });
    pre.addEventListener('mouseleave', function() { button.style.opacity = '0'; });

    button.addEventListener('click', async function() {
      try {
        await navigator.clipboard.writeText(block.textContent);
        button.textContent = 'Copied!';
        setTimeout(function() { button.textContent = 'Copy'; }, 2000);
      } catch (err) {
        button.textContent = 'Failed';
        setTimeout(function() { button.textContent = 'Copy'; }, 2000);
      }
    });
  });

  // Active navigation link highlighting
  const sections = document.querySelectorAll('section[id]');
  const navLinks = document.querySelectorAll('.nav-menu a[href^="#"]');

  function updateActiveLink() {
    let current = '';
    sections.forEach(function(section) {
      const rect = section.getBoundingClientRect();
      if (rect.top <= 100 && rect.bottom >= 100) {
        current = section.getAttribute('id');
      }
    });

    navLinks.forEach(function(link) {
      link.classList.toggle('is-active', link.getAttribute('href') === '#' + current);
    });
  }

  window.addEventListener('scroll', updateActiveLink, { passive: true });
  updateActiveLink();

  // Download button tracking
  const downloadBtn = document.getElementById('download-btn');
  if (downloadBtn) {
    downloadBtn.addEventListener('click', function() {
      // Track download event (could send to analytics)
      console.log('Download initiated');
    });
  }

  // Animated counters on scroll
  const statValues = document.querySelectorAll('.stat-value');
  const counterObserver = new IntersectionObserver(function(entries) {
    entries.forEach(function(entry) {
      if (entry.isIntersecting) {
        const target = entry.target;
        const finalValue = target.textContent;
        // Simple animation - could be enhanced
        counterObserver.unobserve(target);
      }
    });
  }, { threshold: 0.5 });

  statValues.forEach(function(stat) {
    counterObserver.observe(stat);
  });

  // Theme detection (if we add dark/light mode toggle later)
  function getPreferredColorScheme() {
    return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
  }

  // Handle dark/light preference changes
  window.matchMedia('(prefers-color-scheme: dark)').addEventListener('change', function(e) {
    // Could add theme switching logic here
    document.documentElement.setAttribute('data-theme', e.matches ? 'dark' : 'light');
  });

  // Initialize theme
  document.documentElement.setAttribute('data-theme', getPreferredColorScheme());

  // Download button copy to clipboard
  document.querySelectorAll('[data-copy]').forEach(function(button) {
    button.addEventListener('click', async function() {
      const text = this.getAttribute('data-copy');
      try {
        await navigator.clipboard.writeText(text);
        const originalText = this.textContent;
        this.textContent = 'Copied!';
        setTimeout(function() { button.textContent = originalText; }, 2000);
      } catch (err) {
        // Fallback for older browsers
        const textarea = document.createElement('textarea');
        textarea.value = text;
        document.body.appendChild(textarea);
        textarea.select();
        document.execCommand('copy');
        document.body.removeChild(textarea);
        const originalText = this.textContent;
        this.textContent = 'Copied!';
        setTimeout(function() { button.textContent = originalText; }, 2000);
      }
    });
  });

  // Keyboard navigation for cards
  document.querySelectorAll('.feature-card, .download-card').forEach(function(card) {
    card.addEventListener('keydown', function(e) {
      if (e.key === 'Enter' || e.key === ' ') {
        e.preventDefault();
        card.click();
      }
    });
    card.setAttribute('tabindex', '0');
    card.setAttribute('role', 'button');
  });

  // Lazy load images
  if ('IntersectionObserver' in window) {
    const imageObserver = new IntersectionObserver(function(entries, observer) {
      entries.forEach(function(entry) {
        if (entry.isIntersecting) {
          const img = entry.target;
          if (img.dataset.src) {
            img.src = img.dataset.src;
            img.removeAttribute('data-src');
          }
          observer.unobserve(img);
        }
      });
    });

    document.querySelectorAll('img[data-src]').forEach(function(img) {
      imageObserver.observe(img);
    });
  }

})();