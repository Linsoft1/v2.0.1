'use strict';

const path = require('node:path');

function normalizeInstallDirectory(value, env = process.env) {
  if (typeof value !== 'string' || value.trim() === '') {
    throw new TypeError('Vyberte priečinok na inštaláciu.');
  }

  const destination = path.win32.resolve(value.trim());
  const normalizedDestination = destination.toLowerCase();
  const driveRoot = path.win32.parse(destination).root.toLowerCase();

  if (normalizedDestination === driveRoot) {
    throw new Error('Prehliadač nemožno nainštalovať priamo do koreňového priečinka disku.');
  }

  const protectedDirectories = [
    env.WINDIR,
    env.ProgramFiles,
    env['ProgramFiles(x86)']
  ].filter(Boolean).map(directory => path.win32.resolve(directory).toLowerCase());

  for (const protectedDirectory of protectedDirectories) {
    const relative = path.win32.relative(protectedDirectory, normalizedDestination);
    if (relative === '' || (!relative.startsWith('..\\') && relative !== '..' && !path.win32.isAbsolute(relative))) {
      throw new Error('Pre inštaláciu vyberte používateľský priečinok, nie systémový priečinok Windows.');
    }
  }

  return destination;
}

function buildBackendArguments(value, env = process.env) {
  const destination = normalizeInstallDirectory(value, env);
  return ['/S', '/currentuser', `/D=${destination}`];
}

module.exports = { buildBackendArguments, normalizeInstallDirectory };
