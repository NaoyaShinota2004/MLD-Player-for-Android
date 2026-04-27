package com.keitaiwiki.music;

import java.util.ArrayList;
import java.util.HashSet;

public class MLDPlayer {
    private final Channel[] channels;
    private final ArrayList<Event> events;
    private final HashSet<Integer> evtKeys;
    private boolean evtPlayback;
    private boolean finished;
    private float framesPerTick;
    private boolean loopEnabled;
    private boolean loopStopAll;
    private MLD mld;
    private float pendingFrames;
    private int pendingTicks;
    private long position;
    private Sampler.Instance sampler;
    private float sampleRate;
    private boolean seeking;
    private long tickNow;
    private Track[] tracks;
    public static final int EVENT_END = 0;
    public static final int EVENT_LOOP = 1;
    public static final int EVENT_KEY = 2;
    private static final int A4 = 48;

    public MLDPlayer(MLD var1, Sampler var2, float var3) {
        if (var1 == null) {
            throw new NullPointerException("An MLD is required.");
        } else if (var2 == null) {
            throw new NullPointerException("A sampler is required.");
        } else if (Float.isFinite(var3) && !(var3 <= 0.0F)) {
            this.channels = new Channel[30];
            this.events = new ArrayList<>();
            this.evtKeys = new HashSet<>();
            this.evtPlayback = false;
            this.loopEnabled = true;
            this.loopStopAll = true;
            this.mld = var1;
            this.sampler = var2.instance(var3);
            this.sampleRate = var3;
            this.seeking = false;
            this.tracks = new Track[var1.tracks.length];

            for(int var4 = 0; var4 < this.channels.length; ++var4) {
                Channel var5 = this.channels[var4] = new Channel();
                var5.notesOn = new Note[99];
                var5.notesOut = new ArrayList();
            }

            for(int var6 = 0; var6 < this.tracks.length; ++var6) {
                Track var7 = this.tracks[var6] = new Track();
                var7.index = var6;
                var7.mld = var1.tracks[var6];
            }

            this.reset();
        } else {
            throw new IllegalArgumentException("Invalid sampling rate.");
        }
    }

    public void addEventKey(int var1) {
        this.evtKeys.add(var1);
    }

    public void addEventKeys(int[] var1) {
        if (var1 == null) {
            throw new NullPointerException("Key array is required.");
        } else {
            for(int var5 : var1) {
                this.evtKeys.add(var5);
            }

        }
    }

    public double getDuration(boolean var1) {
        return this.mld.getDuration(var1);
    }

    public Event[] getEvents() {
        Event[] var1 = (Event[])this.events.toArray(new Event[0]);
        this.events.clear();
        return var1;
    }

    public boolean getLoopEnabled() {
        return this.loopEnabled;
    }

    public boolean getLoopStopAll() {
        return this.loopStopAll;
    }

    public double getPosition() {
        return (double)this.tickNow / (double)this.mld.tickEnd;
    }

    public double getTime() {
        return (double)this.position / (double)this.sampleRate;
    }

    public boolean isFinished() {
        if (!this.sampler.isFinished()) {
            return false;
        } else {
            for(Track var4 : this.tracks) {
                if (!var4.finished) {
                    return false;
                }
            }

            return true;
        }
    }

    public void removeEventKey(int var1) {
        this.evtKeys.remove(var1);
    }

    public void removeEventKeys(int[] var1) {
        if (var1 == null) {
            throw new NullPointerException("Key array is required.");
        } else {
            for(int var5 : var1) {
                this.evtKeys.remove(var5);
            }

        }
    }

    public int render(float[] var1, int var2, int var3) {
        return this.render(var1, var2, var3, 1.0F, 1.0F, true, true);
    }

    public int render(float[] var1, int var2, int var3, float var4) {
        return this.render(var1, var2, var3, var4, var4, true, true);
    }

    public int render(float[] var1, int var2, int var3, float var4, float var5) {
        return this.render(var1, var2, var3, var4, var5, true, true);
    }

    public int render(float[] var1, int var2, int var3, float var4, float var5, boolean var6, boolean var7) {
        int var8 = 0;
        if (!this.seeking) {
            if (var1 == null) {
                throw new NullPointerException("A sample buffer is required.");
            }

            if (var3 < 0) {
                throw new IllegalArgumentException("Invalid frames.");
            }

            if (var2 < 0 || var2 + var3 * 2 > var1.length) {
                throw new ArrayIndexOutOfBoundsException("Invalid range in sample buffer.");
            }

            if (!Float.isFinite(var4) || var4 < 0.0F) {
                throw new IllegalArgumentException("Invalid left amplitude.");
            }

            if (!Float.isFinite(var5) || var5 < 0.0F) {
                throw new IllegalArgumentException("Invalid right amplitude.");
            }
        }

        if (this.finished) {
            this.pendingFrames = (float)var3;
        }

        while(var3 > 0) {
            if (this.events.size() != 0) {
                return var8;
            }

            while(this.pendingFrames > 0.0F) {
                int var9 = Math.min(var3, (int)Math.floor((double)this.pendingFrames));
                if (!this.seeking) {
                    this.sampler.render(var1, var2, var9, var4, var5, var6, var7);
                }

                var3 -= var9;
                var2 += var9 * 2;
                this.pendingFrames -= (float)var9;
                this.position += (long)var9;
                var8 += var9;
                if (var3 == 0) {
                    return this.finished ? -1 : var8;
                }
            }

            if (this.pendingTicks > 0) {
                this.tickNow += (long)this.pendingTicks;

                for(Channel var12 : this.channels) {
                    for(Note var14 : var12.notesOut) {
                        var14.gateTime -= this.pendingTicks;
                    }
                }

                for(Track var24 : this.tracks) {
                    this.process(var24, this.pendingTicks);
                }

                for(Channel var25 : this.channels) {
                    for(int var26 = 0; var26 < var25.notesOut.size(); ++var26) {
                        Note var27 = (Note)var25.notesOut.get(var26);
                        if (var27.gateTime == 0) {
                            this.sampler.keyOff(var27.channel, var27.key);
                            var25.notesOut.remove(var26--);
                            var25.notesOn[48 + var27.key] = null;
                        }
                    }
                }
            }

            int var18 = this.untilTrack();
            if (var18 == -1) {
                this.finished = true;
                return var8;
            }

            int var21 = this.untilNote();
            this.pendingTicks = var21 == -1 ? var18 : Math.min(var18, var21);
            this.pendingFrames += (float)Math.floor((double)((float)this.pendingTicks * this.framesPerTick));
        }

        return var8;
    }

    public void reset() {
        this.pendingFrames = 0.0F;
        this.pendingTicks = 0;
        this.position = 0L;
        this.tickNow = 0L;
        this.setTempo(48, 125);
        this.events.clear();
        this.sampler.reset();

        for(Channel var4 : this.channels) {
            for(int var5 = 0; var5 < var4.notesOn.length; ++var5) {
                var4.notesOn[var5] = null;
            }

            var4.notesOut.clear();
        }

        for(Track var12 : this.tracks) {
            var12.cuepoint = -1;
            var12.offset = var12.mld.cue;
            var12.ticks = 0;
            var12.finished = var12.offset >= var12.mld.size();
        }

        this.finished = true;

        for(Track var13 : this.tracks) {
            this.process(var13, 0);
            this.finished = this.finished && var13.finished;
        }

    }

    public boolean setLoopEnabled(boolean var1) {
        return this.loopEnabled = var1;
    }

    public boolean setLoopStopAll(boolean var1) {
        return this.loopStopAll = var1;
    }

    public void setPlaybackEventsEnabled(boolean var1) {
        this.evtPlayback = var1;
    }

    public boolean setTime(double var1) {
        if (Double.isFinite(var1) && !(var1 < (double)0.0F)) {
            long var3 = (long)Math.ceil(var1 * (double)this.sampleRate);
            if (var3 == this.position) {
                return this.isFinished();
            } else {
                if (var3 < this.position) {
                    this.reset();
                }

                this.seeking = true;
                this.render((float[])null, 0, (int)(var3 - this.position), 0.0F, 0.0F, false, false);
                this.seeking = false;
                return this.isFinished();
            }
        } else {
            throw new IllegalArgumentException("Invalid seconds.");
        }
    }

    private void process(Track var1, int var2) {
        if (!var1.finished) {
            var1.ticks -= var2;
            if (var1.ticks <= 0) {
                while(var1.ticks == 0) {
                    MLD.Event var3 = (MLD.Event)var1.mld.get(var1.offset);
                    switch (var3.type) {
                        case 0 -> this.evtNote(var1, var3);
                        case 1 -> this.evtExtB(var1, var3);
                        case 2 -> this.evtExtInfo(var1, var3);
                        default -> this.setTrackOffset(var1, var1.offset + 1);
                    }

                    if (var1.finished) {
                        return;
                    }

                    var1.ticks = ((MLD.Event)var1.mld.get(var1.offset)).delta;
                }

            }
        }
    }

    private void setTempo(int var1, int var2) {
        this.framesPerTick = 60.0F * this.sampleRate / (float)(var1 * var2);
    }

    private void setTrackOffset(Track var1, int var2) {
        var1.offset = var2;
        var1.finished = var2 >= var1.mld.size();
        if (var1.finished && this.evtPlayback) {
            boolean var3 = true;

            for(Track var7 : this.tracks) {
                var3 = var3 && var7.finished;
            }

            if (var3) {
                this.events.add(new Event(this.getTime(), 0, 0));
            }

        }
    }

    private int untilNote() {
        int var1 = -1;

        for(Channel var5 : this.channels) {
            for(Note var7 : var5.notesOut) {
                if (var1 == -1 || var7.gateTime < var1) {
                    var1 = var7.gateTime;
                }
            }
        }

        return var1;
    }

    private int untilTrack() {
        int var1 = -1;

        for(Track var5 : this.tracks) {
            if (!var5.finished && (var1 == -1 || var5.ticks < var1)) {
                var1 = var5.ticks;
            }
        }

        return var1;
    }

    private void evtBankChange(Track var1, MLD.Event var2) {
        this.sampler.bankChange(var2.channel, var2.bank);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtCuepoint(Track var1, MLD.Event var2) {
        if (var2.cuepoint == 1 && this.tracks[0].cuepoint != -1) {
            if (this.loopEnabled) {
                if (this.loopStopAll) {
                    this.sampler.stopAll();
                }

                for(Track var10 : this.tracks) {
                    this.setTrackOffset(var10, var10.cuepoint);
                }

                if (this.evtPlayback) {
                    this.events.add(new Event(this.getTime(), 1, 0));
                }
            } else {
                this.setTrackOffset(var1, var1.offset + 1);
            }

        } else {
            this.setTrackOffset(var1, var1.offset + 1);
            if (var2.cuepoint == 0) {
                for(Track var6 : this.tracks) {
                    var6.cuepoint = var6.offset;
                }
            }

        }
    }

    private void evtDrumEnable(Track var1, MLD.Event var2) {
        this.sampler.drumEnable(var2.channel, var2.enable);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtEndOfTrack(Track var1, MLD.Event var2) {
        var1.finished = true;
    }

    private void evtExtB(Track var1, MLD.Event var2) {
        switch (var2.id) {
            case 176 -> this.evtMasterVolume(var1, var2);
            case 179 -> this.evtMasterTune(var1, var2);
            case 186 -> this.evtDrumEnable(var1, var2);
            case 192 -> this.evtTimebaseTempo(var1, var2);
            case 208 -> this.evtCuepoint(var1, var2);
            case 223 -> this.evtEndOfTrack(var1, var2);
            case 224 -> this.evtProgramChange(var1, var2);
            case 225 -> this.evtBankChange(var1, var2);
            case 226 -> this.evtVolume(var1, var2);
            case 227 -> this.evtPanPot(var1, var2);
            case 228 -> this.evtPitchBend(var1, var2);
            case 231 -> this.evtPitchRange(var1, var2);
            default -> this.setTrackOffset(var1, var1.offset + 1);
        }

    }

    private void evtExtInfo(Track var1, MLD.Event var2) {
        this.sampler.sysEx(var2.data);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtNote(Track var1, MLD.Event var2) {
        Channel var3 = this.channels[var2.channel];
        Note var4 = var3.notesOn[48 + var2.key];
        this.setTrackOffset(var1, var1.offset + 1);
        if (this.evtKeys.contains(var2.key)) {
            this.events.add(new Event(this.getTime(), 2, var2.key));
        }

        if (var2.velocity == 0.0F) {
            this.sampler.keyOff(var2.channel, var2.key);
            if (var4 != null) {
                var3.notesOn[48 + var2.key] = null;
                var3.notesOut.remove(var4);
            }

        } else {
            if (!this.seeking) {
                this.sampler.keyOn(var2.channel, var2.key, var2.velocity);
            }

            if (var4 == null) {
                var4 = new Note();
                var4.channel = var2.channel;
                var4.key = var2.key;
                var3.notesOn[48 + var2.key] = var4;
                var3.notesOut.add(var4);
            }

            var4.gateTime = var2.gateTime;
        }
    }

    private void evtMasterVolume(Track var1, MLD.Event var2) {
        this.sampler.masterVolume(var2.volume);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtMasterTune(Track var1, MLD.Event var2) {
        this.sampler.masterTune(var2.semitones);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtPanPot(Track var1, MLD.Event var2) {
        this.sampler.panpot(var2.channel, var2.panpot);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtPitchBend(Track var1, MLD.Event var2) {
        this.sampler.pitchBend(var2.channel, var2.semitones);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtPitchRange(Track var1, MLD.Event var2) {
        this.sampler.pitchBendRange(var2.channel, var2.range);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtProgramChange(Track var1, MLD.Event var2) {
        this.sampler.programChange(var2.channel, var2.program);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    private void evtTimebaseTempo(Track var1, MLD.Event var2) {
        if (var2.timebase != -1) {
            float var3 = this.framesPerTick;
            this.setTempo(var2.timebase, var2.tempo);
            this.pendingFrames = this.pendingFrames * this.framesPerTick / var3;
            this.setTrackOffset(var1, var1.offset + 1);
        }
    }

    private void evtVolume(Track var1, MLD.Event var2) {
        this.sampler.volume(var2.channel, var2.volume);
        this.setTrackOffset(var1, var1.offset + 1);
    }

    public class Event {
        public int data;
        public double time;
        public int type;

        private Event(double var2, int var4, int var5) {
            this.data = var5;
            this.time = var2;
            this.type = var4;
        }
    }

    private class Channel {
        Note[] notesOn;
        ArrayList<Note> notesOut;
    }

    private class Note {
        int channel;
        int gateTime;
        int key;
    }

    private class Track {
        int cuepoint;
        boolean finished;
        int index;
        MLD.Track mld;
        int offset;
        int ticks;
    }
}
