(function () {
  const KEY = 'theme';
  function getTheme() {
    const saved = localStorage.getItem(KEY);
    return saved === 'light' ? 'light' : 'dark';
  }
  function apply(theme) {
    document.documentElement.setAttribute('data-bs-theme', theme);
    if (document.body) document.body.setAttribute('data-bs-theme', theme);
    localStorage.setItem(KEY, theme);
    document.querySelectorAll('.navbar').forEach(function (nav) {
      nav.classList.toggle('navbar-dark', theme === 'dark');
      nav.classList.toggle('navbar-light', theme === 'light');
    });
    document.querySelectorAll('.theme-toggle').forEach(function (btn) {
      btn.textContent = theme === 'dark' ? '☀️' : '🌙';
      btn.setAttribute('aria-label', theme === 'dark' ? 'Svetla tema' : 'Tamna tema');
      btn.title = theme === 'dark' ? 'Svetla tema' : 'Tamna tema';
    });
  }
  window.toggleTheme = function () {
    apply(getTheme() === 'dark' ? 'light' : 'dark');
  };
  apply(getTheme());
  document.addEventListener('DOMContentLoaded', function () {
    apply(getTheme());
    document.querySelectorAll('.theme-toggle').forEach(function (btn) {
      btn.addEventListener('click', window.toggleTheme);
    });
  });
})();
