# Standard NSIS language tables and application-specific messages.
LoadLanguageFile "${NSISDIR}\Contrib\Language files\English.nlf"
LoadLanguageFile "${NSISDIR}\Contrib\Language files\Czech.nlf"

LangString CloseBeforeUpdate ${LANG_ENGLISH} "Close ${APPNAME} and check that its installation folder is writable before updating."
LangString ChooseSafeDirectory ${LANG_ENGLISH} "Choose a new empty folder or an existing ${APPNAME} installation. Official PP and other nonempty folders are protected."
LangString PreviousUninstallFailed ${LANG_ENGLISH} "Could not uninstall the previous Custom installation"
LangString UninstallShortcut ${LANG_ENGLISH} "Uninstall ${APPNAME}"
LangString CloseBeforeUninstall ${LANG_ENGLISH} "Close ${APPNAME} before uninstalling it"
LangString InvalidUninstallDirectory ${LANG_ENGLISH} "This is not an owned Custom installation"

LangString CloseBeforeUpdate ${LANG_CZECH} "Před aktualizací ukončete ${APPNAME} a ověřte, že lze do instalační složky zapisovat."
LangString ChooseSafeDirectory ${LANG_CZECH} "Vyberte novou prázdnou složku nebo existující instalaci ${APPNAME}. Oficiální PP a ostatní neprázdné složky jsou chráněny."
LangString PreviousUninstallFailed ${LANG_CZECH} "Předchozí instalaci Custom se nepodařilo odinstalovat"
LangString UninstallShortcut ${LANG_CZECH} "Odinstalovat ${APPNAME}"
LangString CloseBeforeUninstall ${LANG_CZECH} "Před odinstalováním ukončete ${APPNAME}"
LangString InvalidUninstallDirectory ${LANG_CZECH} "Tato složka neobsahuje platnou instalaci Custom"
