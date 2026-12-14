package com.pilot.slot;

import android.os.Bundle;
import com.badlogic.gdx.backends.android.AndroidApplication;

public class AndroidLauncher extends AndroidApplication {
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        initialize(new PilotSlotApp());
    }
}
