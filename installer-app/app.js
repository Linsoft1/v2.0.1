'use strict';

const api = window.installerApi;
const directoryInput = document.getElementById('install-directory');
const installButton = document.getElementById('install');
const browseButton = document.getElementById('browse');
const errorMessage = document.getElementById('error-message');
const completeErrorMessage = document.getElementById('complete-error');
const busyMessage = document.getElementById('busy-message');
const installScreen = document.getElementById('install-screen');
const completeScreen = document.getElementById('complete-screen');

function setBusy(isBusy) {
  installButton.disabled = isBusy;
  browseButton.disabled = isBusy;
  document.getElementById('close').disabled = isBusy;
  busyMessage.hidden = !isBusy;
}

function showError(message) {
  const target = installScreen.hidden ? completeErrorMessage : errorMessage;
  target.textContent = message;
  target.hidden = false;
}

document.getElementById('minimize').addEventListener('click', () => api.minimize());
document.getElementById('close').addEventListener('click', () => api.close());
document.getElementById('finish').addEventListener('click', () => api.close());

api.onCloseBlocked(() => {
  showError('Počkajte, kým sa inštalácia dokončí.');
});

browseButton.addEventListener('click', async () => {
  errorMessage.hidden = true;
  try {
    const selected = await api.chooseDirectory(directoryInput.value);
    if (selected) directoryInput.value = selected;
  } catch (error) {
    showError(error.message);
  }
});

installButton.addEventListener('click', async () => {
  errorMessage.hidden = true;
  setBusy(true);
  try {
    await api.install(directoryInput.value);
    installScreen.hidden = true;
    completeScreen.hidden = false;
  } catch (error) {
    showError(error.message);
  } finally {
    setBusy(false);
  }
});

document.getElementById('launch').addEventListener('click', async () => {
  const button = document.getElementById('launch');
  completeErrorMessage.hidden = true;
  button.disabled = true;
  try {
    await api.launch();
    await api.close();
  } catch (error) {
    button.disabled = false;
    showError(error.message);
  }
});

api.getInfo().then((info) => {
  document.getElementById('version').textContent = `VERZIA ${info.version}`;
  if (info.platform === 'win32') {
    directoryInput.value = info.defaultDirectory;
    document.getElementById('destination-section').hidden = false;
    return;
  }
  if (info.platform === 'linux') {
    document.getElementById('install-heading').textContent = 'Nainštalovať Linsoft Browser?';
    document.getElementById('install-description').textContent = 'Vyžaduje potvrdenie v systémovom okne správcu. Heslo zadávate iba v systéme.';
    document.getElementById('benefit-one-title').textContent = 'Bezpečné systémové potvrdenie';
    document.getElementById('benefit-one-description').textContent = 'Oprávnenie správcu spracuje PolicyKit, nie tento inštalátor.';
    document.getElementById('benefit-two-title').textContent = 'Zobrazí sa v ponuke aplikácií';
    document.getElementById('benefit-two-description').textContent = 'Debian balík pridá štandardnú položku aj ikonu.';
    document.getElementById('install-footnote').textContent = 'Pred inštaláciou potvrďte systémovú autorizáciu.';
    document.getElementById('footer-platform').textContent = 'LINSOFT · DEBIAN / LINUX';
    document.getElementById('footer-summary').textContent = 'Systémová inštalácia';
    return;
  }

  installButton.disabled = true;
  showError('Tento inštalátor nepodporuje aktuálny operačný systém.');
}).catch((error) => {
  installButton.disabled = true;
  showError(error.message);
});
