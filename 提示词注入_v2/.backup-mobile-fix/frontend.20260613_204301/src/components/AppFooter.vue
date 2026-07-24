<template>
  <footer class="footer">
    <div class="footer-content">
      <div class="footer-section">
        <h4>Prompt Shield v2</h4>
        <p>Advanced AI Prompt Injection Defense Platform</p>
      </div>
      <div class="footer-section">
        <h4>Links</h4>
        <a href="https://github.com/promptshield/promptshield" target="_blank">GitHub</a>
        <a href="https://docs.promptshield.dev" target="_blank">Documentation</a>
        <a href="https://owasp.org/www-project-top-10-for-large-language-model-applications/" target="_blank">OWASP LLM Top 10</a>
      </div>
      <div class="footer-section">
        <h4>Legal</h4>
        <p>MIT License</p>
        <p>For security research and education only</p>
      </div>
    </div>
    <div class="footer-bottom">
      <p> 2025 Prompt Shield Team. All rights reserved.</p>
    </div>
  </footer>
</template>

<style scoped>
.footer {
  background: var(--surface);
  border-top: 1px solid var(--border);
  padding: 40px 40px 20px;
  margin-top: auto;
}

.footer-content {
  max-width: 1400px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 40px;
}

.footer-section h4 {
  font-size: 1rem;
  font-weight: 600;
  color: var(--wood);
  margin-bottom: 12px;
}

.footer-section p {
  font-size: 0.85rem;
  color: var(--text-secondary);
  margin-bottom: 8px;
}

.footer-section a {
  display: block;
  font-size: 0.85rem;
  color: var(--text-secondary);
  text-decoration: none;
  margin-bottom: 8px;
  transition: color 0.2s;
}

.footer-section a:hover {
  color: var(--wood);
}

.footer-bottom {
  max-width: 1400px;
  margin: 20px auto 0;
  padding-top: 20px;
  border-top: 1px solid var(--border);
  text-align: center;
  font-size: 0.8rem;
  color: var(--text-secondary);
}

@media (max-width: 768px) {
  .footer-content {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}
</style>