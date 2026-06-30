package com.wallet.wandroid.ui.common;

import com.journeyapps.barcodescanner.CaptureActivity;

/**
 * ZXing capture screen forced to portrait. The default library CaptureActivity
 * starts in landscape on many devices; the orientation is pinned via the manifest
 * (android:screenOrientation="portrait"), so this subclass only needs to exist.
 */
public class PortraitCaptureActivity extends CaptureActivity {
}
