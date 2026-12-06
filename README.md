# AR Clothes Try-On (FYP)

Android app (Kotlin) that tracks your body with the phone camera and pins a 2D garment on it.
Garments come from a PHP + MySQL backend that you manage in an admin panel.

```
fyp-ar-tryon/
  backend/          PHP + MySQL (API + admin panel)
  android/          Android Studio project (Kotlin, CameraX, MediaPipe Pose)
  sample_clothes/   3 test PNGs (t-shirt, pants, dress) to upload in the admin panel
```

## 1. Backend (XAMPP)

1. Copy the whole `fyp-ar-tryon` folder to `C:\xampp\htdocs\`.
2. Start Apache + MySQL. In phpMyAdmin, import `backend/database.sql`.
3. Check DB login in `backend/config.php` (XAMPP default: root, empty password).
4. Create your admin: `php backend/setup_admin.php admin YourStrongPassword`
5. Open `http://localhost/fyp-ar-tryon/backend/admin/login.php`, log in, go to **Add clothes**, upload the PNGs from `sample_clothes/`.
6. Check the API: `http://localhost/fyp-ar-tryon/backend/api/clothes.php` should show JSON.

## 2. Android app

1. Open the `android/` folder in Android Studio and let Gradle sync. First build downloads the pose model (~5 MB) into `app/src/main/assets/` automatically. If your network blocks it, download `pose_landmarker_lite.task` from the MediaPipe models page and put it there manually.
2. Set the server address in `app/build.gradle.kts` (`API_BASE`):
   - Emulator: `http://10.0.2.2/fyp-ar-tryon/backend/` (already the default)
   - Real phone: `http://<your-PC-LAN-IP>/fyp-ar-tryon/backend/` (same Wi-Fi, allow Apache through Windows Firewall)
3. Run on a **real phone** if you can. Emulator cameras are bad for testing body tracking.

## 3. How to get a good result

- Put the phone on a stand, 2-3 m away, well lit, plain background, full body in frame.
- Tops need shoulders + hips visible. Pants need hips + ankles. Dresses need shoulders + knees. The app shows a hint when something is missing.
- Garment PNGs: front view, transparent background, cropped tightly to the garment, no mannequin.
- Fit per garment is set in the admin panel:
  - `width_scale`: garment width vs body width (sleeves need more).
  - `top_extend`: how far above the top anchor it starts.
  - `bottom_extend`: how far below the bottom anchor the hem hangs.
- Jitter vs lag: edit `OneEuroFilter` (`minCutoff` up = less smoothing, `beta` up = less lag).

## 4. Known limits (say these in your report, examiners respect honesty)

- It is a 2D overlay, not a 3D model. When you turn sideways the garment narrows and keeps following the torso, but it will not show the real side or back of the garment. Past ~60 degrees of turn it looks flat.
- No cloth physics, no occlusion (arms in front of the shirt stay under it).
- Accuracy depends on MediaPipe's body detection: loose/dark backgrounds, bad light, or cropped legs reduce it.
- Not included yet: user accounts, favourites, saving a photo. Good "future work".

## 5. Report ideas

Evaluation you can actually measure: FPS on 2-3 phones, tracking success rate at different distances and lighting, user survey (SUS questionnaire) with 10-20 people, and a comparison of smoothing on/off.
