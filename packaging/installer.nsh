!macro customWelcomePage
  !ifdef MUI_BGCOLOR
    !undef MUI_BGCOLOR
  !endif
  !define MUI_BGCOLOR "081B2D"
  !ifdef MUI_TEXTCOLOR
    !undef MUI_TEXTCOLOR
  !endif
  !define MUI_TEXTCOLOR "F3FAFF"
  !ifdef MUI_PAGE_HEADER_TEXT
    !undef MUI_PAGE_HEADER_TEXT
  !endif
  !define MUI_PAGE_HEADER_TEXT "Linsoft Browser"
  !ifdef MUI_PAGE_HEADER_SUBTEXT
    !undef MUI_PAGE_HEADER_SUBTEXT
  !endif
  !define MUI_PAGE_HEADER_SUBTEXT "Nastavenie a inštalácia prehliadača"
  !ifdef MUI_WELCOMEPAGE_TITLE
    !undef MUI_WELCOMEPAGE_TITLE
  !endif
  !define MUI_WELCOMEPAGE_TITLE "Vitajte v Linsoft Browser"
  !ifdef MUI_WELCOMEPAGE_TEXT
    !undef MUI_WELCOMEPAGE_TEXT
  !endif
  !define MUI_WELCOMEPAGE_TEXT "Získajte rýchly a prehľadný prístup k webu v prostredí Linsoft Browser.$\r$\n$\r$\nV ďalších krokoch vyberiete režim a umiestnenie inštalácie. Súbory sa začnú kopírovať až po potvrdení nastavení."
  !ifdef MUI_FINISHPAGE_TITLE
    !undef MUI_FINISHPAGE_TITLE
  !endif
  !define MUI_FINISHPAGE_TITLE "Linsoft Browser je pripravený"
  !ifdef MUI_FINISHPAGE_TEXT
    !undef MUI_FINISHPAGE_TEXT
  !endif
  !define MUI_FINISHPAGE_TEXT "Inštalácia sa úspešne dokončila.$\r$\n$\r$\nKliknite na Dokončiť. Ak chcete, Linsoft Browser sa potom spustí."
  !ifdef MUI_FINISHPAGE_RUN_TEXT
    !undef MUI_FINISHPAGE_RUN_TEXT
  !endif
  !define MUI_FINISHPAGE_RUN_TEXT "Spustiť Linsoft Browser teraz"
  !insertmacro MUI_PAGE_WELCOME
!macroend

!macro customInstall
  Delete "$DESKTOP\Linsoft Browser.lnk"
  Delete "$DESKTOP\Linsoft Browser 2.0.lnk"
  Delete "$SMPROGRAMS\Linsoft Browser\Linsoft Browser.lnk"
  Delete "$SMPROGRAMS\Linsoft Browser\Linsoft Browser 2.0.lnk"
  Delete "$SMPROGRAMS\Linsoft Browser\Linsoft Browser (Uninstall).lnk"
  RMDir /r "$SMPROGRAMS\Linsoft Browser"

  CreateDirectory "$SMPROGRAMS\Linsoft Browser"
  CopyFiles "$INSTDIR\resources\app.asar.unpacked\assets\linsoft-icon.ico" "$INSTDIR\linsoft-browser-icon.ico"

  CreateShortCut "$DESKTOP\Linsoft Browser.lnk" "$INSTDIR\Linsoft Browser.exe" "" "$INSTDIR\linsoft-browser-icon.ico" 0
  CreateShortCut "$SMPROGRAMS\Linsoft Browser\Linsoft Browser.lnk" "$INSTDIR\Linsoft Browser.exe" "" "$INSTDIR\linsoft-browser-icon.ico" 0
  CreateShortCut "$SMPROGRAMS\Linsoft Browser\Linsoft Browser (Uninstall).lnk" "$INSTDIR\uninst.exe" "" "$INSTDIR\linsoft-browser-icon.ico" 0

  WriteRegStr HKCU "Software\Classes\Applications\Linsoft Browser.exe" "FriendlyAppName" "Linsoft Browser"
  WriteRegStr HKCU "Software\Classes\Applications\Linsoft Browser.exe\shell\open\command" "" "$\"$INSTDIR\Linsoft Browser.exe$\" $\"%1$\""
  WriteRegStr HKCU "Software\Classes\Applications\Linsoft Browser.exe\SupportedTypes" ".html" ""
  WriteRegStr HKCU "Software\Classes\Applications\Linsoft Browser.exe\SupportedTypes" ".htm" ""
  WriteRegStr HKCU "Software\Classes\Applications\Linsoft Browser.exe\SupportedTypes" ".pdf" ""
  System::Call 'shell32::SHChangeNotify(i 0x08000000, i 0, p 0, p 0)'
!macroend

!macro customUnInstall
  Delete "$DESKTOP\Linsoft Browser.lnk"
  Delete "$DESKTOP\Linsoft Browser 2.0.lnk"
  Delete "$SMPROGRAMS\Linsoft Browser\Linsoft Browser.lnk"
  Delete "$SMPROGRAMS\Linsoft Browser\Linsoft Browser 2.0.lnk"
  Delete "$SMPROGRAMS\Linsoft Browser\Linsoft Browser (Uninstall).lnk"
  Delete "$INSTDIR\linsoft-browser-icon.ico"
  DeleteRegKey HKCU "Software\Classes\Applications\Linsoft Browser.exe"
  System::Call 'shell32::SHChangeNotify(i 0x08000000, i 0, p 0, p 0)'
  RMDir "$SMPROGRAMS\Linsoft Browser"
!macroend
