package com.keitaiwiki.music;

public interface Sampler {
    Instance instance(float var1);

    public interface Instance {
        void bankChange(int var1, int var2);

        void drumEnable(int var1, boolean var2);

        boolean isFinished();

        void keyOff(int var1, int var2);

        void keyOn(int var1, int var2, float var3);

        void masterTune(float var1);

        void masterVolume(float var1);

        void panpot(int var1, float var2);

        void pitchBend(int var1, float var2);

        void pitchBendRange(int var1, float var2);

        void programChange(int var1, int var2);

        void render(float[] var1, int var2, int var3);

        void render(float[] var1, int var2, int var3, float var4);

        void render(float[] var1, int var2, int var3, float var4, float var5);

        void render(float[] var1, int var2, int var3, float var4, float var5, boolean var6, boolean var7);

        void reset();

        void stopAll();

        void sysEx(byte[] var1);

        void volume(int var1, float var2);
    }
}
