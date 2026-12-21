package com.rashadooz.carrace;

import android.app.Activity;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

public class MainActivity extends Activity {
    private TurboRaceView game;
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp=getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
            getWindow().setAttributes(lp);
        }
        game=new TurboRaceView(this);
        setContentView(game);
        hideUi();
    }
    private void hideUi(){
        if(Build.VERSION.SDK_INT>=30){getWindow().setDecorFitsSystemWindows(false);WindowInsetsController c=getWindow().getInsetsController();if(c!=null)c.hide(WindowInsets.Type.systemBars());}
        else getWindow().getDecorView().setSystemUiVisibility(5894|1024|512|4096);
    }
    @Override public void onWindowFocusChanged(boolean f){super.onWindowFocusChanged(f);if(f)hideUi();}
    @Override protected void onPause(){if(game!=null)game.saveState();super.onPause();}
    @Override protected void onDestroy(){if(game!=null)game.release();super.onDestroy();}
    @Override public void onBackPressed(){if(game!=null){game.back();}else super.onBackPressed();}
}
