package net.npaka.mediaplayerex;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.LinearLayout;

//サウンドの再生
public class MediaPlayerEx extends Activity implements View.OnClickListener {
    private final static int WC = ViewGroup.LayoutParams.WRAP_CONTENT;
    private final static String TAG_BGM = "bgm";
    private final static String TAG_SE  = "se";
    private MLDMediaPlayer mediaPlayer;//メディアプレーヤー(1)
    private int         soundId;    //サウンドID(5)

    //アクティビティ起動時に呼ばれる
    @Override
    public void onCreate(Bundle bundle) {
        super.onCreate(bundle);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        mediaPlayer = MLDMediaPlayer.create(this, R.raw.action_bgm);
        mediaPlayer.setVolume(1.0f);
        //レイアウトの生成
        LinearLayout layout = new LinearLayout(this);
        layout.setBackgroundColor(Color.WHITE);
        layout.setOrientation(LinearLayout.VERTICAL);
        setContentView(layout);            
        
        //ボタンの生成
        layout.addView(makeButton("BGM再生/停止", TAG_BGM));
        layout.addView(makeButton("SE再生", TAG_SE));
    }
    
    //ボタンの生成
    private Button makeButton(String text, String tag) {
        Button button = new Button(this);
        button.setText(text);
        button.setTag(tag);
        button.setOnClickListener(this);
        button.setLayoutParams(new LinearLayout.LayoutParams(WC, WC));
        return button;
    }
    
    //ボタンクリック時に呼ばれる
    public void onClick(View view) {
        String tag = (String)view.getTag();
        //BGM再生/停止
        if (TAG_BGM.equals(tag)) {
            if (mediaPlayer == null || !mediaPlayer.isPlaying()) {
                playBGM();
            } else {
                stopBGM();
            }
        } 
        //SE再生
        else if (TAG_SE.equals(tag)) {
            playSE();
        }
    }

    //アクティビティ停止時に呼ばれる
    @Override
    public void onStop() {
        super.onStop();
        stopBGM();
    }
    
    //BGMの再生
    private void playBGM() {
        stopBGM();
        try {
            //メディアプレイヤーの生成(1)
            mediaPlayer = MLDMediaPlayer.create(this, R.raw.action_bgm);
            Log.d("MediaPlayerEx", "playBGM");
            mediaPlayer.setLooping(true);
            mediaPlayer.start();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    //BGMの停止
    private void stopBGM() {
        if (mediaPlayer == null) return;
        try {
            //メディアプレイヤーの停止(3)
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    //SEの再生
    private void playSE() {
        //サウンドプールのサウンドの再生(6)
    }
}