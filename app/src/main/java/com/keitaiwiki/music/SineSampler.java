package com.keitaiwiki.music;

import java.util.ArrayList;

public class SineSampler implements Sampler {
    private static final int A4 = 81;

    public Sampler.Instance instance(float var1) {
        if (Float.isFinite(var1) && !(var1 <= 0.0F)) {
            return new Instance(var1);
        } else {
            throw new IllegalArgumentException("Invalid sampling rate.");
        }
    }

    private class Channel {
        float bendBase;
        float bendOut;
        float bendRange;
        int index;
        Note[] notesOn;
        ArrayList<Note> notesOut;
        float volLeft;
        float volLevel;
        float volPanning;
        float volRight;
    }

    private class Note {
        float advance;
        Channel channel;
        float freqBase;
        boolean playing;
        float volBase;
        float volLeftLevel;
        float volLeftTarget;
        float volRightLevel;
        float volRightTarget;
        float wavPhase;
    }

    private class Instance implements Sampler.Instance {
        Channel[] channels = new Channel[16];
        float masterTune;
        float masterVolume;
        float sampleRate;
        float volRate;

        Instance(float var2) {
            this.sampleRate = var2;
            this.volRate = 1.0F / (var2 * 0.1F);

            for(int var3 = 0; var3 < this.channels.length; ++var3) {
                Channel var4 = this.channels[var3] = SineSampler.this.new Channel();
                var4.index = var3;
                var4.notesOn = new Note[127];
                var4.notesOut = new ArrayList();
            }

            this.reset();
        }

        public void bankChange(int var1, int var2) {
        }

        public void drumEnable(int var1, boolean var2) {
        }

        public boolean isFinished() {
            for(Channel var4 : this.channels) {
                if (var4.notesOut.size() != 0) {
                    return false;
                }
            }

            return true;
        }

        public void keyOff(int var1, int var2) {
            if (var1 >= 0 && var1 < this.channels.length && 81 + var2 >= 0 && 81 + var2 < 128) {
                Channel var3 = this.channels[var1];
                Note var4 = var3.notesOn[81 + var2];
                if (var4 != null) {
                    var4.playing = false;
                    var4.volBase = 0.0F;
                }

            }
        }

        public void keyOn(int var1, int var2, float var3) {
            if (Float.isFinite(var3) && !(var3 < 0.0F)) {
                if (var1 >= 0 && var1 < this.channels.length && 81 + var2 >= 0 && 81 + var2 < 128) {
                    Channel var4 = this.channels[var1];
                    Note var5 = var4.notesOn[81 + var2];
                    if (var5 == null) {
                        var5 = var4.notesOn[81 + var2] = SineSampler.this.new Note();
                        var4.notesOut.add(var5);
                        var5.channel = var4;
                        var5.volLeftLevel = 0.0F;
                        var5.volRightLevel = 0.0F;
                        var5.wavPhase = 0.0F;
                    }

                    var5.freqBase = (float)((double)440.0F * Math.pow((double)2.0F, (double)var2 / (double)12.0F));
                    var5.playing = true;
                    var5.volBase = var3;
                }
            } else {
                throw new IllegalArgumentException("Invalid velocity.");
            }
        }

        public void masterTune(float var1) {
            if (!Float.isFinite(var1)) {
                throw new IllegalArgumentException("Invalid semitones.");
            } else {
                this.masterTune = (float)Math.pow((double)2.0F, (double)var1);
            }
        }

        public void masterVolume(float var1) {
            if (Float.isFinite(var1) && !(var1 < 0.0F)) {
                this.masterVolume = var1;
            } else {
                throw new IllegalArgumentException("Invalid volume.");
            }
        }

        public void panpot(int var1, float var2) {
            if (Float.isFinite(var2) && !(var2 < -1.0F) && !(var2 > 1.0F)) {
                if (var1 >= 0 && var1 < this.channels.length) {
                    Channel var3 = this.channels[var1];
                    var3.volPanning = (var2 + 1.0F) / 2.0F;
                    var3.volLeft = (1.0F - var3.volPanning) * var3.volLevel;
                    var3.volRight = var3.volPanning * var3.volLevel;
                }
            } else {
                throw new IllegalArgumentException("Invalid panpot.");
            }
        }

        public void pitchBend(int var1, float var2) {
            if (!Float.isFinite(var2)) {
                throw new IllegalArgumentException("Invalid semitones.");
            } else if (var1 >= 0 && var1 < this.channels.length) {
                Channel var3 = this.channels[var1];
                var3.bendBase = var2;
                var3.bendOut = (float)Math.pow((double)2.0F, (double)(var3.bendBase * var3.bendRange));
            }
        }

        public void pitchBendRange(int var1, float var2) {
            if (Float.isFinite(var2) && !(var2 < 0.0F)) {
                if (var1 >= 0 && var1 < this.channels.length) {
                    Channel var3 = this.channels[var1];
                    var3.bendRange = var2;
                    var3.bendOut = (float)Math.pow((double)2.0F, (double)(var3.bendBase * var3.bendRange));
                }
            } else {
                throw new IllegalArgumentException("Invalid range.");
            }
        }

        public void programChange(int var1, int var2) {
        }

        public void render(float[] var1, int var2, int var3) {
            this.render(var1, var2, var3, 1.0F, true, true);
        }

        public void render(float[] var1, int var2, int var3, float var4) {
            this.render(var1, var2, var3, var4, true, true);
        }

        public void render(float[] var1, int var2, int var3, float var4, boolean var5, boolean var6) {
            this.render(var1, var2, var3, var4, var4, var5, var6);
        }

        public void render(float[] var1, int var2, int var3, float var4, float var5) {
            this.render(var1, var2, var3, var4, var5, true, true);
        }

        public void render(float[] var1, int var2, int var3, float var4, float var5, boolean var6, boolean var7) {
            if (var1 == null) {
                throw new NullPointerException("A sample buffer is required.");
            } else if (var3 < 0) {
                throw new IllegalArgumentException("Invalid frames.");
            } else if (var2 >= 0 && var2 + var3 * 2 <= var1.length) {
                if (Float.isFinite(var4) && !(var4 < 0.0F)) {
                    if (Float.isFinite(var5) && !(var5 < 0.0F)) {
                        if (var6) {
                            for(int var8 = var3 * 2 - 1; var8 >= 0; --var8) {
                                var1[var2 + var8] = 0.0F;
                            }
                        }

                        for(Channel var11 : this.channels) {
                            this.chanRender(var11, var1, var2, var3, var4, var5);
                        }

                        if (var7) {
                            for(int var13 = var3 * 2 - 1; var13 >= 0; --var13) {
                                var1[var2 + var13] = Math.min(Math.max(var1[var2 + var13], -1.0F), 1.0F);
                            }
                        }

                    } else {
                        throw new IllegalArgumentException("Invalid right.");
                    }
                } else {
                    throw new IllegalArgumentException("Invalid left.");
                }
            } else {
                throw new ArrayIndexOutOfBoundsException("Invalid range in sample buffer.");
            }
        }

        public void reset() {
            this.masterTune = 1.0F;
            this.masterVolume = 1.0F;

            for(Channel var4 : this.channels) {
                var4.bendBase = 0.0F;
                var4.bendOut = 1.0F;
                var4.bendRange = 2.0F;
                var4.volLevel = 1.0F;
                var4.volPanning = 0.5F;
                var4.volLeft = 0.5F;
                var4.volRight = 0.5F;

                for(int var5 = 0; var5 < var4.notesOn.length; ++var5) {
                    var4.notesOn[var5] = null;
                }

                for(Note var6 : var4.notesOut) {
                    var6.playing = false;
                    var6.volBase = 0.0F;
                }
            }

        }

        public void stopAll() {
            for(Channel var4 : this.channels) {
                for(int var5 = 0; var5 < var4.notesOn.length; ++var5) {
                    var4.notesOn[var5] = null;
                }

                for(Note var6 : var4.notesOut) {
                    var6.playing = false;
                    var6.volBase = 0.0F;
                }
            }

        }

        public void sysEx(byte[] var1) {
        }

        public void volume(int var1, float var2) {
            if (Float.isFinite(var2) && !(var2 < 0.0F)) {
                if (var1 >= 0 && var1 < this.channels.length) {
                    Channel var3 = this.channels[var1];
                    var3.volLevel = var2;
                    var3.volLeft = (1.0F - var3.volPanning) * var3.volLevel;
                    var3.volRight = var3.volPanning * var3.volLevel;
                }
            } else {
                throw new IllegalArgumentException("Invalid volume.");
            }
        }

        private void chanRender(Channel var1, float[] var2, int var3, int var4, float var5, float var6) {
            float var7 = this.masterTune * var1.bendOut;
            var5 *= var1.volLeft;
            var6 *= var1.volRight;

            for(int var8 = 0; var8 < var1.notesOut.size(); ++var8) {
                if (this.noteRender((Note)var1.notesOut.get(var8), var2, var3, var4, var1.volLeft * var5, var1.volRight * var6, var7)) {
                    var1.notesOut.remove(var8--);
                }
            }

            for(int var12 = 0; var12 < var1.notesOn.length; ++var12) {
                Note var9 = var1.notesOn[var12];
                if (var9 != null && !var9.playing) {
                    var1.notesOn[var12] = null;
                }
            }

        }

        private float ease(float var1, float var2) {
            return var1 < var2 ? Math.min(var2, var1 + this.volRate) : (var1 > var2 ? Math.max(var2, var1 - this.volRate) : var1);
        }

        private boolean noteRender(Note var1, float[] var2, int var3, int var4, float var5, float var6, float var7) {
            float var8 = var1.freqBase * var7;
            float var9 = var8 / this.sampleRate;
            var1.volLeftTarget = var1.volBase * var5;
            var1.volRightTarget = var1.volBase * var6;

            for(int var10 = 0; var10 < var4; ++var10) {
                float var11 = this.sample(var1, var9);
                int var10001 = var3++;
                var2[var10001] += var11 * var1.volLeftLevel;
                var10001 = var3++;
                var2[var10001] += var11 * var1.volRightLevel;
                var1.volLeftLevel = this.ease(var1.volLeftLevel, var1.volLeftTarget);
                var1.volRightLevel = this.ease(var1.volRightLevel, var1.volRightTarget);
                if (!var1.playing && var1.volLeftLevel == 0.0F && var1.volRightLevel == 0.0F) {
                    return true;
                }
            }

            return false;
        }

        private float sample(Note var1, float var2) {
            float var3 = (float)Math.sin((double)var1.wavPhase * Math.PI * (double)2.0F);
            var1.wavPhase = (var1.wavPhase + var2) % 1.0F;
            return var3;
        }

        public void sysExt(byte[] var1) {
        }

        private float volAdjust(float var1, float var2) {
            return var1 < var2 ? Math.min(var1 + this.volRate, var2) : Math.max(var1 - this.volRate, var2);
        }
    }
}
