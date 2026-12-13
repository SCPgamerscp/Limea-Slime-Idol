package dev.limea.idol;

/** All timing is measured in server ticks, including wind-up and recovery. */
public enum Routine {
    IDLE(40), WALK(16), DANCE_BARRAGE(64), BOUNCE_STEP(60), SHOUT_BEAM(50),
    PRISON_CAST(40), BODY_PRESS(40), SUMMON(40), HUG(44), ENCORE(60), DEATH(52), SPOTLIGHT(68);
    public final int length;
    Routine(int length){this.length=length;}
    public String clip(){return (this==SPOTLIGHT?SUMMON:this).name().toLowerCase(java.util.Locale.ROOT);}
    public boolean loop(){return this==IDLE||this==WALK;}
    public static int cooldown(boolean encore, boolean fever, int jitter){
        return encore?28+jitter/2:fever?42+jitter/2:60+jitter;
    }
    public int face(int t){
        int f=t%length;
        return switch(this){
            case IDLE -> f==34||f==37?52:f==35||f==36?51:3;
            case WALK -> 4;
            case DANCE_BARRAGE -> f<10?17:f<26?7:f<44?45:8;
            case BOUNCE_STEP -> f%20<5?17:f%20<16?5:10;
            case SHOUT_BEAM -> f<11?22:f>41?21:new int[]{56,59,60,56,58,57}[(f/3)%6];
            case PRISON_CAST -> f<20?17:7;
            case BODY_PRESS -> f<24?18:22;
            case SUMMON -> f<16?6:45;
            case HUG -> f<16?16:f<35?14:5;
            case SPOTLIGHT -> f<22?45:30;
            case ENCORE -> f<14?34:f<27?51:f<44?30:6;
            case DEATH -> t<17?35:t<30?36:51;
        };
    }
}
