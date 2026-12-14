# carlauncher

![Mazda launcher installed in car](docs/images/mazda-launcher.jpg)

An Android launcher inspired by the original Mazda Tribute factory stereo. Features six programmable shortcut buttons and volume control using an on-screen rotary knob.

Designed for a 9" 1280×720 Android 13 head unit installed in a Mazda Tribute. Should also work on other landscape Android head units running API 26+.

---

## Installing on the Head Unit

### 1. Build the APK

In Android Studio: **Build → Build Bundle(s) / APK(s) → Build APK(s)**

The APK will be at:

```
app/build/outputs/apk/debug/carlauncher.apk
```

---

### 2. Copy to a USB Stick

Copy `carlauncher.apk` to the root of a FAT32-formatted USB stick.

---

### 3. Install from the Head Unit

1. Plug the USB stick into the head unit
2. Open the **File Manager** app on the head unit
3. Navigate to the USB drive and tap `carlauncher.apk`
4. Follow the install prompts — tap **Install** when asked

---

### 4. Set as Default Launcher

1. Press the **Home button** on the head unit
2. A dialog will appear asking which launcher to use — select **carlauncher**
3. Tap **Always**

If no dialog appears, set it manually in **Settings → Apps → Default Apps → Home App** and select carlauncher.

---

### 5. Assign Shortcut Buttons

All six shortcut buttons are programmable:

1. **Tap** a button to assign an app
2. Pick the app from the list
3. **Long-press** a button at any time to reassign it

![Tap to set tiles](screenshots/home_empty.png)

---

## App Drawer

Tap **All Apps** to browse every installed app. Long-press any app to add it to the **Favorites** section at the top.

![App drawer](screenshots/app_drawer.png)

---

## Updating the App

1. Build a new APK in Android Studio — it outputs as `carlauncher.apk` automatically
2. Copy `carlauncher.apk` to the root of a USB stick
3. Plug the USB stick into the head unit
4. Open **All Apps** — the update button in the top-right will turn green if `carlauncher.apk` is detected
5. Tap the update button and select **Install**

---

## Troubleshooting

| Problem | Fix |
|---|---|
| App not visible after install | Press Home button — launchers don't appear in the app drawer |
| No install prompt when tapping APK | Go to Settings → Apps → Special App Access → Install Unknown Apps → File Manager → Allow |
| Launcher reverts after reboot | Settings → Apps → Default Apps → Home App → select carlauncher |
| Shortcut buttons reset after update | Long-press each button and reassign |
| Update button says no APK found | Make sure the file is named exactly `carlauncher.apk` and is at the root of the USB stick |
| Factory settings locked | Try password `8888` or `3368` |

---

## Note on ADB

Many aftermarket head units do not support ADB over USB — the USB ports operate in host mode (for USB drives and CarPlay) rather than device mode. The ESSGOO unit this was built on falls into this category. USB stick installation is the recommended method for units where ADB is unavailable.