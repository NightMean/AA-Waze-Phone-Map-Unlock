# How It Works

## Waze Map on This Phone

Waze asks Android Auto whether a car is connected, and hides its phone map if the answer is yes. The module changes this answer to no, but only for Waze.

It hooks one method in Android Auto (`com.google.android.projection.gearhead`): `ProjectionStateProvider.query(...)`. When the caller is `com.waze`, the method returns `CarConnectionState = 0` (not connected).

Modules that mirror the whole phone screen hook many more parts of Android Auto. Together with another mirroring app, such as [KM Auto](https://koalamirror.com), such hooks can collide and crash Android Auto. This module leaves those parts alone.

## Keep Phone Focus

Android has only one active screen. When you touch the car screen in KM Auto, the car screen becomes the active one, and the Waze map on your phone can stop following your car or jump around. This option makes Waze on the phone active again after each touch.

- The phone becomes active again about 1 second after your last touch on the car screen.
- While a keyboard is open on the car screen, the car screen stays active. After you close the keyboard, or tap a text field without typing, the phone becomes active again after about 4 seconds.
- Nothing happens when Waze is not visible on the phone.

The option is experimental. It is not confirmed that the lost focus causes these map problems, and the option has not been tested in a car.

### Requirements

The option runs inside Android itself, so the module needs **System Framework** in its scope. Restart the phone after you add it, and after each update of the module.

It needs Android 16 or newer, and was checked on Android 16 and 17. If it cannot run, the app shows a notice, the framework log shows the reason, and the Waze map option still works.

The option calls Android's window manager and hooks no methods, so it does not overlap with KM Auto's hooks.

### Log Entries

The framework log shows `Phone focus ready` after a restart. When you use KM Auto, it shows `Car display ... connected` and `Returned focus to the phone`.
