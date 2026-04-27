package com.keitaiwiki.music;
import android.os.Build;
import android.util.Log;

import java.io.*;
import java.nio.file.*;
import java.util.*;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;

public class MLD {
    ADPCM[] adpcms;
    double duration;
    byte[] header;
    long tickEnd;
    long tickLoop;
    Track[] tracks;
    int contentType;
    boolean hasFemaleVocals;
    boolean hasImageData;
    boolean hasMaleVocals;
    boolean hasMusicEvents;
    boolean hasOtherVocals;
    boolean hasTextData;
    boolean hasWaveData;
    byte[] ainf;
    byte[] auth;
    String copy;
    int[] cuep;
    String date;
    byte[] exst;
    int note;
    String prot;
    int sorc;
    String supt;
    byte[] thrd;
    String titl;
    String vers;
    static final int CUEPOINT_START = 0;
    static final int CUEPOINT_END = 1;
    static final int EVENT_TYPE_UNKNOWN = -1;
    static final int EVENT_TYPE_NOTE = 0;
    static final int EVENT_TYPE_EXT_B = 1;
    static final int EVENT_TYPE_EXT_INFO = 2;
    static final int EVENT_MASTER_VOLUME = 176;
    static final int EVENT_MASTER_TUNE = 179;
    static final int EVENT_PART_CONFIGURATION = 185;
    static final int EVENT_PAUSE = 189;
    static final int EVENT_STOP = 190;
    static final int EVENT_RESET = 191;
    static final int EVENT_TIMEBASE_TEMPO = 192;
    static final int EVENT_CUEPOINT = 208;
    static final int EVENT_JUMP = 209;
    static final int EVENT_NOP = 222;
    static final int EVENT_END_OF_TRACK = 223;
    static final int EVENT_PROGRAM_CHANGE = 224;
    static final int EVENT_BANK_CHANGE = 225;
    static final int EVENT_VOLUME = 226;
    static final int EVENT_PANPOT = 227;
    static final int EVENT_PITCHBEND = 228;
    static final int EVENT_CHANNEL_ASSIGN = 229;
    static final int EVENT_PITCHBEND_RANGE = 231;
    static final int EVENT_WAVE_CHANNEL_VOLUME = 232;
    static final int EVENT_WAVE_CHANNEL_PANPOT = 233;
    static final int EVENT_X_DRUM_ENABLE = 186;
    private static final int FOURCC_ADAT = 1633968500;
    private static final int FOURCC_AINF = 1634299494;
    private static final int FOURCC_AUTH = 1635087464;
    private static final int FOURCC_COPY = 1668247673;
    private static final int FOURCC_CUEP = 1668638064;
    private static final int FOURCC_DATE = 1684108389;
    private static final int FOURCC_EXST = 1702392692;
    private static final int FOURCC_MELO = 1835363439;
    private static final int FOURCC_NOTE = 1852798053;
    private static final int FOURCC_PROT = 1886547828;
    private static final int FOURCC_SORC = 1936683619;
    private static final int FOURCC_SUPT = 1937076340;
    private static final int FOURCC_THRD = 1953002084;
    private static final int FOURCC_TITL = 1953068140;
    private static final int FOURCC_TRAC = 1953653091;
    private static final int FOURCC_VERS = 1986359923;
    static final int NOTE_3 = 0;
    static final int NOTE_4 = 1;

    public MLD(byte[] var1) {
        this(var1, 0, var1.length);
    }

    public MLD(byte[] var1, int var2, int var3) {
        if (var1 == null) {
            throw new NullPointerException("A byte buffer is required.");
        } else if (var3 < 0) {
            throw new IllegalArgumentException("Invalid length.");
        } else if (var2 >= 0 && (var3 < 0 || var2 + var3 <= var1.length)) {
            try {
                ByteArrayInputStream var4 = new ByteArrayInputStream(var1, var2, var3);

                try {
                    this.parse(new DataInputStream(var4));
                } catch (Throwable var8) {
                    try {
                        var4.close();
                    } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                    }

                    throw var8;
                }

                var4.close();
            } catch (IOException var9) {
                throw new RuntimeException(var9.getMessage());
            }
        } else {
            throw new ArrayIndexOutOfBoundsException("Invalid range in byte buffer.");
        }
    }

    public MLD(InputStream var1) throws IOException {
        this.parse(var1 instanceof DataInputStream ? (DataInputStream)var1 : new DataInputStream(var1));
    }

    public MLD(Path var1) throws IOException {
        this.parse(new DataInputStream(Files.newInputStream(var1)));
    }

    public String getCopyright() {
        return this.copy;
    }

    public String getDate() {
        return this.date;
    }

    public double getDuration(boolean var1) {
        return !var1 && this.tickLoop != -1L ? Double.POSITIVE_INFINITY : this.duration;
    }

    public String getTitle() {
        return this.titl;
    }

    public String getVersion() {
        return this.vers;
    }

    private ADPCM adpcm(Reader var1) {
        if (var1.u32() != 1633968500) {
            throw new RuntimeException("Missing \"adat\" chunk.");
        } else {
            ADPCM var2 = new ADPCM();
            var2.data = var1.bytes(var1.u32());
            return var2;
        }
    }

    private void inspect() {
        double var1 = (double)0.009765625F;
        long var3 = 0L;
        int[] var5 = new int[this.tracks.length];
        int[] var6 = new int[this.tracks.length];
        this.duration = (double)0.0F;
        this.tickEnd = 0L;
        this.tickLoop = -1L;

        for(int var7 = 0; var7 < this.tracks.length; ++var7) {
            Track var8 = this.tracks[var7];
            if (var8.size() != 0) {
                var5[var7] = 0;
                var6[var7] = ((Event)var8.get(0)).delta;
            } else {
                var6[var7] = -1;
            }
        }

        while(true) {
            int var11 = -1;

            for(int var12 = 0; var12 < this.tracks.length; ++var12) {
                int var9 = var6[var12];
                if (var9 != -1 && (var11 == -1 || var9 < var11)) {
                    var11 = var9;
                }
            }

            if (var11 == -1) {
                this.tickLoop = -1L;
                return;
            }

            this.duration += (double)var11 * var1;
            var3 += (long)var11;
            this.tickEnd = Math.max(this.tickEnd, var3);

            for(int var13 = 0; var13 < this.tracks.length; ++var13) {
                if (var6[var13] != -1) {
                    var6[var13] -= var11;
                }
            }

            for(int var14 = 0; var14 < this.tracks.length; ++var14) {
                if (var6[var14] == 0) {
                    Track var15 = this.tracks[var14];
                    Event var10 = (Event)var15.get(var5[var14]++);
                    if (var5[var14] < var15.size()) {
                        var6[var14] = ((Event)var15.get(var5[var14])).delta;
                    } else {
                        var6[var14] = -1;
                    }

                    if (var10.type == 1 && var10.id == 223) {
                        var6[var14] = -1;
                    } else {
                        --var14;
                        if (var10.type == 0) {
                            this.tickEnd = Math.max(this.tickEnd, var3 + (long)var10.gateTime);
                        } else if (var10.type == 1) {
                            if ((var10.id & 240) == 192) {
                                var1 = (double)60.0F / (double)(var10.timebase * var10.tempo);
                            } else if (var10.id == 208) {
                                if (var10.cuepoint == 0) {
                                    this.tickLoop = var3;
                                } else if (this.tickLoop != -1L) {
                                    this.tickEnd = var3;
                                    return;
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private void parse(DataInputStream var1) throws IOException {
        if (var1.readInt() != 1835363439) {
            throw new RuntimeException("Missing \"melo\" signature.");
        } else {
            int var2 = var1.readInt();
            if (var2 < 0) {
                throw new RuntimeException("Unsupported file length.");
            } else {
                byte[] var3 = new byte[8 + var2];

                int var5;
                for(int var4 = 8; var4 < var3.length; var4 += var5) {
                    var5 = var1.read(var3, var4, var3.length - var4);
                    if (var5 == -1) {
                        throw new RuntimeException("Unexpected EOF.");
                    }
                }

                this.adpcms = new ADPCM[0];
                this.note = 0;
                Reader var7 = new Reader(var3, 8, var2);
                this.header(var7);

                for(int var6 = 0; var6 < this.adpcms.length; ++var6) {
                    this.adpcms[var6] = this.adpcm(var7);
                }

                for(int var8 = 0; var8 < this.tracks.length; ++var8) {
                    this.tracks[var8] = this.track(this.note, var8, var7);
                }

                this.inspect();
            }
        }
    }

    private Track track(int var1, int var2, Reader var3) {
        if (var3.u32() != 1953653091) {
            throw new RuntimeException("Missing \"trac\" chunk.");
        } else {
            Track var4 = new Track();
            var4.index = var2;
            var3 = var3.reader(var3.u32());

            for(int var5 = var3.offset + this.cuep[var2]; !var3.isEOF(); var4.add(this.event(var1, var2, var3))) {
                if (var3.offset == var5) {
                    var4.cue = var4.size();
                }
            }

            return var4;
        }
    }

    private String shiftJIS(byte[] var1) {
        try {
            return new String(var1, "Shift_JIS");
        } catch (Exception var3) {
            return null;
        }
    }

    private float volumeToAmplitude(float var1) {
        return var1 == 0.0F ? 0.0F : (float)Math.pow((double)2.0F, (double)((1.0F - var1) * -96.0F / 20.0F));
    }

    private void header(Reader var1) {
        var1 = var1.reader(var1.u16());
        this.header = var1.bytes(var1.length);
        var1.offset -= var1.length;
        this.contentType = var1.u16();
        if ((this.contentType & '\uff00') == 512) {
            int var2 = this.contentType & 255;
            this.hasMusicEvents = (var2 & 1) != 0;
            this.hasWaveData = (var2 & 2) != 0;
            this.hasTextData = (var2 & 4) != 0;
            this.hasImageData = (var2 & 8) != 0;
            this.hasFemaleVocals = (var2 & 16) != 0;
            this.hasMaleVocals = (var2 & 32) != 0;
            this.hasOtherVocals = (var2 & 64) != 0;
        }

        if (this.contentType != 257) {
            throw new RuntimeException(String.format("Unsupported content type: 0x%04X", this.contentType));
        } else {
            int var6 = var1.u8();
            if (var6 > 4) {
                throw new RuntimeException("Invalid track count: " + var6);
            } else {
                this.cuep = new int[var6];
                this.tracks = new Track[var6];

                while(!var1.isEOF()) {
                    int var3 = var1.u32();
                    Reader var4 = var1.reader(var1.u16());
                    switch (var3) {
                        case 1634299494:
                            this.headerAINF(var4);
                            break;
                        case 1635087464:
                            this.headerAUTH(var4);
                            break;
                        case 1668247673:
                            this.headerCOPY(var4);
                            break;
                        case 1668638064:
                            this.headerCUEP(var4);
                            break;
                        case 1684108389:
                            this.headerDATE(var4);
                            break;
                        case 1702392692:
                            this.headerEXST(var4);
                            break;
                        case 1852798053:
                            this.headerNOTE(var4);
                            break;
                        case 1886547828:
                            this.headerPROT(var4);
                            break;
                        case 1936683619:
                            this.headerSORC(var4);
                            break;
                        case 1937076340:
                            this.headerSUPT(var4);
                            break;
                        case 1953002084:
                            this.headerTHRD(var4);
                            break;
                        case 1953068140:
                            this.headerTITL(var4);
                            break;
                        case 1986359923:
                            this.headerVERS(var4);
                    }
                }

            }
        }
    }

    private void headerAINF(Reader var1) {
        this.ainf = var1.bytes(var1.length);
        if (this.ainf.length > 0) {
            this.adpcms = new ADPCM[this.ainf[0] & 255];
        }

    }

    private void headerAUTH(Reader var1) {
        this.auth = var1.bytes(var1.length);
    }

    private void headerCOPY(Reader var1) {
        this.copy = this.shiftJIS(var1.bytes(var1.length));
    }

    private void headerCUEP(Reader var1) {
        for(int var2 = 0; var2 < this.cuep.length; ++var2) {
            this.cuep[var2] = var1.u32();
        }

    }

    private void headerDATE(Reader var1) {
        this.date = this.shiftJIS(var1.bytes(var1.length));
    }

    private void headerEXST(Reader var1) {
        this.exst = var1.bytes(var1.length);
    }

    private void headerNOTE(Reader var1) {
        this.note = var1.u16();
        if (this.note >> 1 != 0) {
            throw new RuntimeException(String.format("Invalid \"note\": 0x%04X" + this.note));
        }
    }

    private void headerPROT(Reader var1) {
        this.prot = this.shiftJIS(var1.bytes(var1.length));
    }

    private void headerSORC(Reader var1) {
        this.sorc = var1.u8();
    }

    private void headerSUPT(Reader var1) {
        this.supt = this.shiftJIS(var1.bytes(var1.length));
    }

    private void headerTHRD(Reader var1) {
        this.thrd = var1.bytes(var1.length);
    }

    private void headerTITL(Reader var1) {
        this.titl = this.shiftJIS(var1.bytes(var1.length));
    }

    private void headerVERS(Reader var1) {
        this.vers = this.shiftJIS(var1.bytes(var1.length));
    }

    private Event event(int var1, int var2, Reader var3) {
        Event var4 = new Event();
        var4.offset = var3.offset;
        var4.delta = var3.u8();
        var4.status = var3.u8();
        if ((var4.status & 63) != 63) {
            return this.eventNote(var1, var2, var4, var3);
        } else {
            var4.id = var3.u8();
            if (var4.id >= 240) {
                return this.eventExtInfo(var4, var3);
            } else if (var4.id < 128) {
                var4.type = -1;
                var4.data = var3.bytes(2);
                return var4;
            } else {
                var4.type = 1;
                var4.param = var3.u8();
                var4.channelIndex = var4.param >> 6;
                var4.channel = var2 << 2 | var4.channelIndex;
                if ((var4.id & 240) == 192) {
                    return this.eventTimebaseTempo(var4);
                } else {
                    switch (var4.id) {
                        case 176:
                            return this.eventMasterVolume(var4);
                        case 177:
                        case 178:
                        case 180:
                        case 181:
                        case 182:
                        case 183:
                        case 184:
                        case 185:
                        case 187:
                        case 188:
                        case 189:
                        case 190:
                        case 191:
                        case 192:
                        case 193:
                        case 194:
                        case 195:
                        case 196:
                        case 197:
                        case 198:
                        case 199:
                        case 200:
                        case 201:
                        case 202:
                        case 203:
                        case 204:
                        case 205:
                        case 206:
                        case 207:
                        case 210:
                        case 211:
                        case 212:
                        case 213:
                        case 214:
                        case 215:
                        case 216:
                        case 217:
                        case 218:
                        case 219:
                        case 220:
                        case 221:
                        case 222:
                        case 223:
                        case 229:
                        case 230:
                        case 232:
                        case 233:
                        default:
                            return var4;
                        case 179:
                            return this.eventMasterTune(var4);
                        case 186:
                            return this.eventDrumEnable(var4);
                        case 208:
                            return this.eventCuepoint(var4);
                        case 209:
                            return this.eventJump(var4);
                        case 224:
                            return this.eventProgramChange(var4);
                        case 225:
                            return this.eventBankChange(var4);
                        case 226:
                            return this.eventVolume(var4);
                        case 227:
                            return this.eventPanPot(var4);
                        case 228:
                            return this.eventPitchBend(var4);
                        case 231:
                            return this.eventPitchBendRange(var4);
                    }
                }
            }
        }
    }

    private Event eventBankChange(Event var1) {
        var1.bank = var1.param & 63;
        return var1;
    }

    private Event eventCuepoint(Event var1) {
        var1.cuepoint = var1.param;
        return var1;
    }

    private Event eventDrumEnable(Event var1) {
        var1.channel = var1.param >> 3 & 15;
        var1.enable = (var1.param & 1) != 0;
        return var1;
    }

    private Event eventExtInfo(Event var1, Reader var2) {
        var1.type = 2;
        var1.data = var2.bytes(var2.u16());
        return var1;
    }

    private Event eventJump(Event var1) {
        var1.jumpCount = var1.param & 15;
        var1.jumpId = var1.param >> 4 & 3;
        var1.jumpPoint = var1.param >> 6;
        return var1;
    }

    private Event eventMasterTune(Event var1) {
        var1.semitones = (float)((var1.param & 127) - 64) / 64.0F;
        return var1;
    }

    private Event eventMasterVolume(Event var1) {
        var1.volume = this.volumeToAmplitude((float)(var1.param & 127) / 127.0F);
        return var1;
    }

    private Event eventNote(int var1, int var2, Event var3, Reader var4) {
        var3.type = 0;
        var3.channelIndex = var3.status >> 6;
        var3.gateTime = var4.u8();
        var3.keyNumber = var3.status & 63;
        if (var1 == 0) {
            var3.octaveShift = 0;
            var3.velocity = 1.0F;
        } else {
            int var5 = var4.u8();
            var3.octaveShift = var5 << 30 >> 30;
            var3.velocity = (float)(var5 >> 2) / 63.0F;
        }

        var3.channel = var2 << 2 | var3.channelIndex;
        var3.key = var3.octaveShift * 12 + var3.keyNumber - 24;
        return var3;
    }

    private Event eventPanPot(Event var1) {
        int var2 = var1.param & 63;
        var1.panpot = var2 < 32 ? (float)var2 / 32.0F - 1.0F : (float)(var2 - 32) / 31.0F;
        return var1;
    }

    private Event eventPitchBend(Event var1) {
        var1.semitones = (float)((var1.param & 63) - 32) / 3200.0F;
        return var1;
    }

    private Event eventPitchBendRange(Event var1) {
        var1.range = (float)(var1.param & 63);
        return var1;
    }

    private Event eventProgramChange(Event var1) {
        var1.program = var1.param & 63;
        return var1;
    }

    private Event eventTimebaseTempo(Event var1) {
        var1.bank = var1.id;
        var1.tempo = var1.param;
        var1.timebase = (var1.id & 7) == 7 ? -1 : ((var1.id & 15) > 7 ? 15 : 6) << (var1.id & 7);
        var1.id = 192;
        return var1;
    }

    private Event eventVolume(Event var1) {
        var1.volume = this.volumeToAmplitude((float)(var1.param & 63) / 63.0F);
        return var1;
    }

    class ADPCM {
        byte[] data;
    }

    class Event {
        int channel;
        byte[] data;
        int delta;
        int id;
        int key;
        int offset;
        int param;
        int status;
        int type;
        int channelIndex;
        int gateTime;
        int keyNumber;
        int octaveShift;
        float velocity;
        int bank;
        int cuepoint;
        boolean enable;
        int jumpCount;
        int jumpId;
        int jumpPoint;
        float panpot;
        int program;
        float range;
        float semitones;
        int tempo;
        int timebase;
        float volume;
    }

    class Reader {
        byte[] data;
        int length;
        int offset;
        int start;

        Reader(byte[] var2, int var3, int var4) {
            this.data = var2;
            this.length = var4;
            this.offset = var3;
            this.start = var3;
        }

        byte[] bytes(int var1) {
            if (this.offset + var1 > this.start + this.length) {
                throw new RuntimeException("Unexpected EOF.");
            } else {
                byte[] var2 = new byte[var1];
                System.arraycopy(this.data, this.offset, var2, 0, var1);
                this.offset += var1;
                return var2;
            }
        }

        boolean isEOF() {
            return this.offset == this.start + this.length;
        }

        Reader reader(int var1) {
            Reader var2 = MLD.this.new Reader(this.data, this.offset, var1);
            this.skip(var1);
            return var2;
        }

        void skip(int var1) {
            if (this.offset + var1 > this.start + this.length) {
                throw new RuntimeException("Unexpected EOF.");
            } else {
                this.offset += var1;
            }
        }

        int u8() {
            if (this.offset == this.start + this.length) {
                throw new RuntimeException("Unexpected EOF.");
            } else {
                return this.data[this.offset++] & 255;
            }
        }

        int u16() {
            int var1 = this.u8() << 8;
            return var1 | this.u8();
        }

        int u32() {
            int var1 = this.u16() << 16;
            if (var1 < 0) {
                throw new RuntimeException("Unsupported U32 value.");
            } else {
                return var1 | this.u16();
            }
        }
    }

    class Track extends ArrayList<Event> {
        int cue;
        int index;
    }
}
