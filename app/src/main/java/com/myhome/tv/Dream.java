package com.myhome.tv;

import android.service.dreams.DreamService;

public class Dream extends DreamService {
    private Ambient ambient;

    @Override
    public void onAttachedToWindow() {
        super.onAttachedToWindow();
        setInteractive(false);
        setFullscreen(true);
        ambient = new Ambient(this);
        setContentView(ambient);
    }

    @Override
    public void onDreamingStarted() {
        super.onDreamingStarted();
        ambient.start();
    }

    @Override
    public void onDreamingStopped() {
        ambient.stop();
        super.onDreamingStopped();
    }
}
