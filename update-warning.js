window.linsoftUpdateWarning.onStart(({ version, deadline }) => {
  document.getElementById('description').textContent = `Linsoft Browser sa reštartuje a nainštaluje verziu ${version}.`;
  const countdown = document.getElementById('countdown');
  const render = () => {
    const seconds = Math.max(0, Math.ceil((deadline - Date.now()) / 1000));
    countdown.textContent = `Automatický reštart o ${seconds} s.`;
    if (seconds === 0) clearInterval(timer);
  };
  const timer = setInterval(render, 1000);
  render();
});
document.getElementById('later').addEventListener('click', () => window.linsoftUpdateWarning.choose('later'));
document.getElementById('install').addEventListener('click', () => window.linsoftUpdateWarning.choose('install'));
