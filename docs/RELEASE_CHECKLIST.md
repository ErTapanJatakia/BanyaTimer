# BanyaTimer V1.0.0 release-readiness checklist

## Engineering and build
- [x] Application ID fixed: `com.banyatimer.app`.
- [x] Version fixed: `1.0.0`, version code `1`.
- [x] Offline-first scope; no network permission or runtime service dependencies.
- [x] Release signing workflow checks the expected certificate fingerprint.
- [x] Latest recorded GitHub Actions build and unit-test job passed (Run #7).
- [x] Signed APK artifact generated and verified (Run #7).
- [x] Timer state and absolute phase deadline persisted independently of Activity lifetime.
- [x] Recovery logic catches up through elapsed heat/rest phases after process recreation.
- [x] Unit tests cover start/pause, phase transitions, multi-phase catch-up, completion and resume.
- [ ] Fresh CI run passes on the release-readiness branch.
- [ ] Physical-device process-death and background recovery test on a phone.
- [ ] Physical-device process-death and background recovery test on a tablet.
- [ ] Device reboot / manual clock-change behaviour assessed.
- [ ] English and Russian UI review on physical devices.
- [ ] Accessibility and layout review on phone and tablet.

## Store and ownership
- [x] Proprietary ownership notice added: All Rights Reserved.
- [ ] RuStore listing assets and metadata reviewed.
- [ ] Final signed APK downloaded and retained by owner.
- [ ] Owner uploads V1.0.0 to RuStore.
- [ ] Owner confirms RuStore publication.

Do not change `versionName = "1.0.0"` or `versionCode = 1` until the owner explicitly confirms that the app has been uploaded to RuStore and published. This checklist does not authorise a version change.
