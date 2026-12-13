package com.azset.mazerunner;

import java.util.Random;

/** Original 16-bar loops. Compose once, then let the audio device loop the PCM. */
final class ChipTrack {
    static final int RATE = 22050;
    private static final double TAU = Math.PI * 2;
    private final Random noise = new Random(37);
    private final int tick;
    private final float[] mix;

    private ChipTrack(int bpm) {
        tick = Math.round(RATE * 15f / bpm); // one sixteenth note
        mix = new float[tick * 16 * 16];
    }

    static float[] compose(boolean play) {
        ChipTrack track = new ChipTrack(play ? 128 : 96);
        track.arrange(play);
        return track.mix;
    }

    private void arrange(boolean play) {
        // Bass, then chord tones. The two themes share a key and a turnaround.
        int[][] harmony = {
            {38,53,57,60,64}, {34,53,57,62,65}, {41,53,57,60,67},
            {36,52,55,60,62}, {43,53,58,62,69}, {33,52,55,61,64}
        };
        int[] changes = play ? new int[]{0,0,1,3,0,4,1,5,0,2,1,3,4,1,3,5}
                             : new int[]{0,1,2,3,0,4,1,5,1,2,0,3,4,1,3,5};
        int[][] hook = play ? new int[][]{
            {74,0,69,72,0,74,77,76}, {74,0,69,0,65,67,69,0},
            {77,76,74,0,72,0,69,72}, {67,0,72,74,76,0,72,0}
        } : new int[][]{
            {69,0,0,72,74,0,76,0}, {77,0,74,0,0,69,0,0},
            {72,0,0,69,67,0,65,0}, {64,0,67,0,0,72,0,0}
        };
        int[] arp = {1,3,2,4,3,2,4,2};
        int[] bass = play ? new int[]{0,3,6,8,11,14} : new int[]{0,6,10};
        for (int bar=0;bar<16;bar++) {
            int at = bar*16;
            int[] chord = harmony[changes[bar]];
            for (int beat:bass)
                note(at+beat, chord[0]+(beat==11 ? 12 : 0), play?2:4, .23, 0);
            for (int i=0;i<8;i++) {
                int n = hook[bar%4][i];
                if (bar%8==7) n = new int[]{69,0,73,76,0,73,69,0}[i];
                if (bar>=8 && i==0) n+=12;
                if (n>0) {
                    note(at+2*i,n,play?2:3,.16,1);
                    note(at+2*i+3,n,2,.042,1);
                }
                note(at+2*i+1,chord[arp[i]],play?2:4,.082,2);
                if (play || i%2==1) drum(at+2*i,2);
            }
            drum(at,0);
            drum(at+(play?6:10),0);
            if (play) drum(at+10,0);
            drum(at+4,1);
            drum(at+12,1);
            if (bar%4==3) drum(at+15,2);
        }
    }

    private void note(int at, int midi, int length, double gain, int voice) {
        double step = TAU*440*Math.pow(2,(midi-69)/12.0)/RATE;
        int count = tick*length;
        for (int i=0;i<count;i++) {
            double phase = i*step, s = Math.sin(phase);
            double wave = switch (voice) {
                case 0 -> s + .28*Math.sin(2*phase);
                case 1 -> .82*s + .22*Math.sin(phase*3) + .11*Math.sin(phase*5);
                default -> s + .38*Math.sin(phase*2.003);
            };
            double fade = 1.0-i/(double)count;
            double env = Math.min(1,i/85.0)*fade*(voice==0?1:fade);
            mix[(at*tick+i)%mix.length] += (float)(gain*wave*env);
        }
    }

    private void drum(int at, int kind) {
        int size = RATE*(kind==2?45:165)/1000;
        double prev=0;
        for (int i=0;i<size;i++) {
            double t=i/(double)RATE;
            double r=noise.nextDouble()*2-1;
            double wave = switch(kind) {
                case 0 -> .36*Math.sin(TAU*(52*t+1.7*(1-Math.exp(-57*t))));
                case 1 -> .105*r+.075*Math.sin(TAU*181*t);
                default -> .048*(r-prev);
            };
            prev=r;
            mix[(at*tick+i)%mix.length] += (float)(wave*Math.exp(-5.0*i/size));
        }
    }
}
