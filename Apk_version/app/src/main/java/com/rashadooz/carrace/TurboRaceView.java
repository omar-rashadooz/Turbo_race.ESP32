package com.rashadooz.carrace;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.*;
import android.media.AudioManager;
import android.media.ToneGenerator;
import android.view.MotionEvent;
import android.view.View;
import android.os.SystemClock;
import java.util.Random;

/** RASHADOOZ RACE — standalone Android edition. */
public class TurboRaceView extends View {
    private enum Screen { HOME, GARAGE, SETTINGS, GAME, PAUSE, OVER }
    private Screen screen = Screen.HOME;
    private final Paint p = new Paint(3);
    private final SharedPreferences prefs;
    private final Random random = new Random();
    private ToneGenerator tones;
    private boolean sound = true, vibration = true;
    private int coins, selectedCar, score, best, playerLane = 2, upgrades[][] = new int[16][5];
    private boolean[] unlocked = new boolean[16];
    private float roadScroll, spawnTimer, gameSpeed = 1f, lastFrame, boostTimer;
    private int runCoins, lives=3;
    private static final String[] PARTS = {"ENGINE","TURBO","CHASSIS","TIRES","GEARBOX"};
    private static final int[] BASE_COST = {120,150,130,100,140};
    private static final int[] CAR_COST = {0,250,500,850,1250,1750,2300,3000,3800,4700,5800,7000,8500,10200,12200,14500};
    private static final int[] CAR_POWER = {62,66,70,75,80,86,92,99,106,114,122,131,140,150,161,174};
    private static final int[] COLORS = {0xffed3545,0xff2474ff,0xffffb52e,0xff9b55e8,0xff19b9a6,0xffd8e1ee,0xffec6c2c,0xff65c84c,0xffef4e9a,0xff49c8e8,0xff8b9aad,0xffd4bb42,0xff4d5fe8,0xffb84a35,0xff42a5a0,0xffeeeeee};
    private static class Obstacle { int lane; float y; boolean coin; }
    private final Obstacle[] obstacles = new Obstacle[14];
    private int obstacleCount;
    private long lastTick;

    public TurboRaceView(Context c) {
        super(c);
        prefs = c.getSharedPreferences("rashadooz_race", Context.MODE_PRIVATE);
        coins = prefs.getInt("coins", 500);
        best = prefs.getInt("best", 0);
        selectedCar = prefs.getInt("car", 0);
        sound = prefs.getBoolean("sound", true);
        vibration = prefs.getBoolean("vibration", true);
        for(int i=0;i<16;i++){unlocked[i]=prefs.getBoolean("unlock"+i,i==0); for(int j=0;j<5;j++) upgrades[i][j]=prefs.getInt("u"+i+"_"+j,0);}
        try { tones = new ToneGenerator(AudioManager.STREAM_MUSIC, 75); } catch(Exception ignored){}
        setLayerType(View.LAYER_TYPE_SOFTWARE,null);
        setKeepScreenOn(true);
        for(int i=0;i<obstacles.length;i++) obstacles[i]=new Obstacle();
        lastTick=SystemClock.uptimeMillis();
    }
    private void save(){ SharedPreferences.Editor e=prefs.edit().putInt("coins",coins).putInt("best",best).putInt("car",selectedCar).putBoolean("sound",sound).putBoolean("vibration",vibration); for(int i=0;i<16;i++){e.putBoolean("unlock"+i,unlocked[i]);for(int j=0;j<5;j++)e.putInt("u"+i+"_"+j,upgrades[i][j]);} e.apply();}
    private void tone(int t,int ms){if(sound&&tones!=null)try{tones.startTone(t,ms);}catch(Exception ignored){}}
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas); float sx=getWidth()/1000f, sy=getHeight()/560f; canvas.save(); canvas.scale(sx,sy); long now=SystemClock.uptimeMillis(); float dt=Math.min(.04f,(now-lastTick)/1000f); lastTick=now; if(screen==Screen.GAME) update(dt); drawBackground(canvas); switch(screen){case HOME:drawHome(canvas);break;case GARAGE:drawGarage(canvas);break;case SETTINGS:drawSettings(canvas);break;case GAME:drawGame(canvas);break;case PAUSE:drawGame(canvas);panel(canvas,"PAUSED","RACE IS WAITING");button(canvas,360,300,280,62,"RESUME",0xff16c7c0);button(canvas,360,382,280,62,"MAIN MENU",0xff27364e);break;case OVER:drawGame(canvas);panel(canvas,"RACE OVER","SCORE  "+score+"     BEST  "+best);button(canvas,360,300,280,62,"RACE AGAIN",0xff16c7c0);button(canvas,360,382,280,62,"MAIN MENU",0xff27364e);break;} canvas.restore(); postInvalidateDelayed(16);}
    private void drawBackground(Canvas c){c.drawColor(0xff070e19); for(int i=0;i<28;i++){p.setColor(i%2==0?0xff102235:0xff0b1727); c.drawCircle((i*173)%1000,(i*97)%560,1+(i%3),p);} }
    private void text(Canvas c,String s,float x,float y,int size,int color,boolean bold){p.setColor(color);p.setTextSize(size);p.setTypeface(bold?Typeface.create("sans-serif-condensed",Typeface.BOLD):Typeface.create("sans-serif",Typeface.NORMAL));p.setTextAlign(Paint.Align.CENTER);c.drawText(s,x,y,p);}
    private void round(Canvas c,float x,float y,float w,float h,int color,float r){p.setColor(color);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
    private void button(Canvas c,float x,float y,float w,float h,String label,int color){round(c,x,y+5,w,h,0xff030812,14);round(c,x,y,w,h,color,14);text(c,label,x+w/2,y+h/2+8,25,0xfff4f8ff,true);}
    private void title(Canvas c,String a,String b){text(c,a,500,74,55,0xff25d9ed,true);text(c,b,500,111,18,0xff9aa9bd,true);}
    private void panel(Canvas c,String a,String b){round(c,245,145,510,315,0xee101c2e,25);text(c,a,500,220,43,0xffffffff,true);text(c,b,500,265,22,0xffb5c5d8,true);}
    private void drawLogoCar(Canvas c,float x,float y,float scale,int color){c.save();c.translate(x,y);c.scale(scale,scale);round(c,-37,-55,74,112,0xff02050a,12);round(c,-30,-62,60,112,color,13);round(c,-23,-38,46,29,0xff70d7f5,5);round(c,-23,2,46,25,0xff70d7f5,4);round(c,-28,-56,12,5,0xffffe88a,2);round(c,16,-56,12,5,0xffffe88a,2);round(c,-38,-35,8,24,0xff05080c,3);round(c,30,-35,8,24,0xff05080c,3);round(c,-38,18,8,24,0xff05080c,3);round(c,30,18,8,24,0xff05080c,3);c.restore();}
    private void drawHome(Canvas c){title(c,"RASHADOOZ RACE","TURBO EDITION  •  SIX-LANE STREET SERIES");round(c,350,135,300,170,0xff111d30,25);drawLogoCar(c,500,224,1.15f,COLORS[selectedCar]);text(c,"RASHADOOZ",500,340,46,0xff22d9ed,true);text(c,"COINS  "+coins+"     BEST  "+best,500,374,19,0xffffd34e,true);button(c,115,420,210,65,"START",0xff16a6a9);button(c,345,420,210,65,"GARAGE",0xff315b9b);button(c,575,420,210,65,"SETTINGS",0xff55458f);button(c,805,420,150,65,"QUIT",0xffa83b4c);button(c,365,505,270,42,"DEVELOPER ACCOUNT",0xff263a50);}
    private void drawGarage(Canvas c){title(c,"GARAGE","16 MACHINES  •  BUILT TO DOMINATE");text(c,"WALLET  "+coins+"  COINS",850,68,21,0xffffd34e,true);int idx=selectedCar;round(c,45,135,340,330,0xff111d30,22);drawLogoCar(c,215,285,1.55f,COLORS[idx]);text(c,String.format("CAR %02d  /  16",idx+1),215,390,28,0xffffffff,true);text(c,"POWER  "+(CAR_POWER[idx]+upgradePower(idx)),215,425,21,0xff25d9ed,true);text(c,unlocked[idx]?"OWNED":"PRICE  "+CAR_COST[idx]+" COINS",215,452,18,0xffffd34e,true);
      for(int i=0;i<16;i++){int col=i%8,row=i/8;float x=420+col*70,y=145+row*100;round(c,x,y,58,78, i==idx?0xff176d7b:0xff1a293d,10);drawLogoCar(c,x+29,y+37,.38f,COLORS[i]);text(c,""+(i+1),x+29,y+70,15,0xffffffff,true);if(!unlocked[i])text(c,"LOCK",x+29,y+91,10,0xffffc45c,true);}
      // upgrades panel
      text(c,"UPGRADES",660,315,21,0xfff2f7ff,true);
      for(int j=0;j<5;j++){float x=405+j*112;round(c,x,330,103,125,0xff14243a,12);text(c,PARTS[j],x+51,355,13,0xffb9cce0,true);for(int k=0;k<4;k++){round(c,x+12+k*20,372,15,9,k<upgrades[idx][j]?0xff26d5c5:0xff43536a,3);}text(c,"LV "+upgrades[idx][j]+"/4",x+51,405,14,0xffffffff,true);text(c,""+upgradeCost(j,upgrades[idx][j]),x+51,428,12,0xffffd34e,true);}
      button(c,45,485,150,48,"BACK",0xff34445d);button(c,220,485,165,48,unlocked[idx]?"SELECT":"BUY CAR",0xff168e91);text(c,"TAP A PART TO UPGRADE  •  TAP A CAR TO SELECT",690,510,14,0xff9aabc0,true);}
    private int upgradePower(int car){int n=0;for(int v:upgrades[car])n+=v;return n*3;}
    private int upgradeCost(int part,int level){return level>=4?0:BASE_COST[part]*(level+1)*(selectedCar+1)/2;}
    private void drawSettings(Canvas c){title(c,"SETTINGS","MAKE THE RACE YOURS");panel(c,"GAME OPTIONS","");button(c,330,270,340,60,"SOUND  :  "+(sound?"ON":"OFF"),0xff315b9b);button(c,330,350,340,60,"VIBRATION  :  "+(vibration?"ON":"OFF"),0xff55458f);button(c,360,445,280,58,"BACK",0xff34445d);}
    private void start(){screen=Screen.GAME;score=0;runCoins=0;lives=3+upgrades[selectedCar][2]/2;playerLane=2;roadScroll=0;spawnTimer=.5f;obstacleCount=0;gameSpeed=1f+upgrades[selectedCar][0]*.035f+upgrades[selectedCar][1]*.025f;boostTimer=0;lastTick=SystemClock.uptimeMillis();tone(ToneGenerator.TONE_PROP_ACK,100);}
    private void update(float dt){if(boostTimer>0)boostTimer-=dt;float effectiveSpeed=gameSpeed*(boostTimer>0?1.65f:1f);roadScroll+=dt*effectiveSpeed*280;spawnTimer-=dt;if(spawnTimer<=0&&obstacleCount<obstacles.length){Obstacle o=obstacles[obstacleCount++];o.lane=random.nextInt(6);o.y=-50;o.coin=random.nextInt(100)<36;spawnTimer=Math.max(.48f,1.05f-gameSpeed*.08f);gameSpeed=Math.min(2.2f,gameSpeed+dt*.012f);}for(int i=0;i<obstacleCount;i++){Obstacle o=obstacles[i];o.y+=dt*effectiveSpeed*235;if(o.y>405){if(!o.coin){score+=10;}obstacles[i]=obstacles[--obstacleCount];i--;continue;}if(o.y>330&&o.y<385&&o.lane==playerLane){if(o.coin){coins+=15;runCoins+=15;save();tone(ToneGenerator.TONE_DTMF_9,75);}else{lives--;tone(ToneGenerator.TONE_SUP_ERROR,180);score=Math.max(0,score-25);if(vibration)performHapticFeedback(android.view.HapticFeedbackConstants.LONG_PRESS);if(lives<=0){screen=Screen.OVER;best=Math.max(best,score);save();} }o.y=500;}}score+=(int)(dt*effectiveSpeed*3); }
    private void drawGame(Canvas c){text(c,"RASHADOOZ RACE",500,35,24,0xff25d9ed,true);text(c,"SCORE  "+score,115,38,19,0xffffffff,true);text(c,"COINS  "+coins,865,38,19,0xffffd34e,true);text(c,"LIVES  "+lives,500,38,18,0xffff7885,true);
      // perspective road with six lanes
      Path road=new Path();road.moveTo(265,560);road.lineTo(390,75);road.lineTo(610,75);road.lineTo(735,560);road.close();p.setShader(new LinearGradient(390,75,500,560,0xff343d4c,0xff171f2c,Shader.TileMode.CLAMP));c.drawPath(road,p);p.setShader(null);
      p.setColor(0xffe9edf2);p.setStrokeWidth(5);for(int i=1;i<6;i++){float top=390+i*22,bot=265+i*78;for(int y=-100;y<650;y+=90){float yy=(y+(int)roadScroll%90);float t=(yy-75)/485f;float x1=390+i*44+(i-3)*12*t;float x2=265+i*78;float xx=x1+(x2-x1)*t;c.drawLine(xx,yy,xx,yy+34*(.4f+t),p);}}
      // side neon rails
      p.setColor(0xff20cde0);p.setStrokeWidth(5);c.drawLine(390,75,265,560,p);c.drawLine(610,75,735,560,p);
      for(int i=0;i<obstacleCount;i++){Obstacle o=obstacles[i];float x=500+(o.lane-2.5f)*(42+o.y*.10f);float sc=.45f+o.y/600f;if(o.coin){p.setColor(0xffffcf32);c.drawCircle(x,o.y,10*sc,p);p.setColor(0xffffed91);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(3f);c.drawCircle(x,o.y,7*sc,p);p.setStyle(Paint.Style.FILL);}else drawLogoCar(c,x,o.y,sc,COLORS[(o.lane+3)%16]);}
      float px=500+(playerLane-2.5f)*67;drawLogoCar(c,px,420,1.05f,COLORS[selectedCar]);text(c,"◀",90,490,52,0xff28d8e9,true);text(c,"▶",910,490,52,0xff28d8e9,true);button(c,405,490,150,48,"PAUSE",0xff31445f);button(c,590,490,170,48,"NITRO",0xffb45b25);}
    private void move(int d){playerLane=Math.max(0,Math.min(5,playerLane+d));tone(ToneGenerator.TONE_PROP_BEEP,35);}
    @Override public boolean onTouchEvent(MotionEvent e){if(e.getAction()!=MotionEvent.ACTION_DOWN)return true;float x=e.getX()*1000/getWidth(),y=e.getY()*560/getHeight();switch(screen){case HOME:if(y>400&&y<500){if(x<335)start();else if(x<565)screen=Screen.GARAGE;else if(x<795)screen=Screen.SETTINGS;else{save();((android.app.Activity)getContext()).finish();}}else if(y>=500){try{getContext().startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW,android.net.Uri.parse("https://github.com/omar-rashadooz")));}catch(Exception ignored){}}break;case GARAGE:if(y>480&&x<200){screen=Screen.HOME;save();break;}if(y>480&&x<400){if(unlocked[selectedCar]){save();screen=Screen.HOME;}else if(coins>=CAR_COST[selectedCar]){coins-=CAR_COST[selectedCar];unlocked[selectedCar]=true;tone(ToneGenerator.TONE_PROP_ACK,120);save();}break;}if(y>=130&&y<330&&x>=410){int col=Math.max(0,Math.min(7,(int)((x-420)/70)));int row=y<235?0:1;int idx=row*8+col;if(idx<16)selectedCar=idx;break;}if(y>=330&&y<460&&x>=400){int part=Math.max(0,Math.min(4,(int)((x-405)/112)));int level=upgrades[selectedCar][part],cost=upgradeCost(part,level);if(unlocked[selectedCar]&&level<4&&coins>=cost){coins-=cost;upgrades[selectedCar][part]++;tone(ToneGenerator.TONE_PROP_ACK,100);save();}break;}break;case SETTINGS:if(y>260&&y<340)sound=!sound;else if(y>340&&y<420)vibration=!vibration;else if(y>430){screen=Screen.HOME;}save();break;case GAME:if(y>465&&x>380&&x<570)screen=Screen.PAUSE;else if(y>465&&x>=570&&x<790){boostTimer=2.2f;tone(ToneGenerator.TONE_PROP_ACK,160);}else if(x<250)move(-1);else if(x>750)move(1);else if(y<150&&x>850)move(1);break;case PAUSE:if(y>280&&y<370){screen=Screen.GAME;lastTick=SystemClock.uptimeMillis();}else if(y>370){screen=Screen.HOME;save();}break;case OVER:if(y>280&&y<370)start();else if(y>370){screen=Screen.HOME;save();}break;}invalidate();return true;}
    @Override public void onWindowFocusChanged(boolean hasWindowFocus){super.onWindowFocusChanged(hasWindowFocus);}
    public void saveState(){save();}
    public void back(){if(screen==Screen.GAME)screen=Screen.PAUSE;else if(screen==Screen.PAUSE||screen==Screen.OVER||screen==Screen.GARAGE||screen==Screen.SETTINGS)screen=Screen.HOME;else ((android.app.Activity)getContext()).finish(); invalidate();}
    public void release(){if(tones!=null){tones.release();tones=null;}save();}
}
