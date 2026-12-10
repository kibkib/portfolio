# Linux GTK x86_64 first-run qualification

The tar.gz contains a Linux AMD64 launcher and Zulu 21.0.5 runtime. No system
Java installation is required. Use a disposable Ubuntu desktop VM/account with
GTK 3 and the native libraries reported by `ldd`. Windows packaging and tar
inspection do not prove that the Linux GUI runs. Linux runtime qualification
is **pending** until this checklist is completed on the exact downloaded hash.

1. Use the prepared r11 tar.gz and SHA256SUMS.txt from the same release folder. In the
   download directory run `sha256sum --check SHA256SUMS.txt --ignore-missing`.
2. Extract into a fresh user directory, without sudo:

   ```sh
   mkdir -p "$HOME/pp-custom-test"
   tar -xzf PortfolioPerformanceCustom-kibkib-v0.90.0-r11-linux-gtk-x86_64.tar.gz -C "$HOME/pp-custom-test"
   cd "$HOME/pp-custom-test/portfolio-custom"
   test -x PortfolioPerformanceCustom
   test -x plugins/name.abuchen.zulu.jre.linux.x86_64_21.0.5/jre/bin/java
   plugins/name.abuchen.zulu.jre.linux.x86_64_21.0.5/jre/bin/java -version
   ldd ./PortfolioPerformanceCustom
   ./PortfolioPerformanceCustom -nosplash -nl en
   ```

3. Check that the window title, Welcome and About all show Portfolio Performance
   Custom and kibkib-v0.90.0-r11. About must show Linux x86_64 and bundled Java
   21.0.5. Record the Ubuntu release, session type (Wayland/X11) and architecture.
4. Without `-data` or a custom user.home override, verify the default workspace
   is `~/.PortfolioPerformanceCustom/workspace`. The official PP workspace and
   existing settings must remain separate. Verify no official update action is
   offered. No Custom updater is active; no file association is installed.
5. Open only a test copy of a portfolio. Check all six functional patches:
   security performance detail refresh on period changes; Calculation Items and
   initial/final valuation labels; Trades shared period/totals; last-purchase
   columns in their three intended views; monetary display precision 0/1/2 and
   CSV; reset a renamed dashboard widget and reopen its menu to verify that the
   reset action is disabled. Check the widget information tooltip and add a new
   series widget. Its reset action should start disabled. Check Czech translations
   using `-nl cs` on a subsequent launch.
6. Quit and restart with the same workspace. Verify preferences and recent files
   survive, and compare the test portfolio's financial values with Windows.
   Preserve launch logs and screenshots of the title, Welcome and About.

Report the artifact SHA-256, actual results and failures. A running process or
successful `java -version` alone is not a passed GUI test. Do not mark the Linux
build fully tested until these observations are recorded. There are no Flatpak,
AppImage, DEB or RPM packages in this stage.
