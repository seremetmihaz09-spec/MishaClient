package dev.astral.axtrnl;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.openal.AL10;
import org.lwjgl.stb.STBVorbis;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.libc.LibCStdlib;

import java.io.File;
import java.nio.IntBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;

public final class Music extends Axtrnl.Module {
    private int source, buffer, next, volume = 100;

    @Override
    public java.util.List<Axtrnl.Setting> settings() {
        return java.util.List.of(
            new Axtrnl.Setting(() -> "Громкость: " + volume + "%", () -> {
                volume = volume % 100 + 25;
                if (source != 0) AL10.alSourcef(source, AL10.AL_GAIN, volume / 100f);
            }),
            new Axtrnl.Setting(() -> "Следующая песня", () -> {
                if (!enabled()) return;
                MinecraftClient mc = MinecraftClient.getInstance();
                onDisable(mc);
                onEnable(mc);
            }));
    }

    public Music() {
        super("Music", GLFW.GLFW_KEY_UNKNOWN);
    }

    @Override
    protected void onEnable(MinecraftClient mc) {
        File dir = new File(mc.runDirectory, "music");
        dir.mkdirs();
        File[] songs = dir.listFiles((d, n) -> n.toLowerCase().endsWith(".ogg"));
        if (songs == null || songs.length == 0) {
            say(mc, "Положите .ogg файлы в папку music");
            return;
        }
        Arrays.sort(songs);
        File song = songs[next++ % songs.length];

        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer channels = stack.mallocInt(1);
            IntBuffer rate = stack.mallocInt(1);
            ShortBuffer pcm;
            try {
                byte[] bytes = java.nio.file.Files.readAllBytes(song.toPath());
                java.nio.ByteBuffer data = org.lwjgl.system.MemoryUtil.memAlloc(bytes.length);
                data.put(bytes).flip();
                pcm = STBVorbis.stb_vorbis_decode_memory(data, channels, rate);
                org.lwjgl.system.MemoryUtil.memFree(data);
                if (pcm == null) say(mc, "Размер файла: " + bytes.length + " байт");
            } catch (java.io.IOException e) {
                say(mc, "Ошибка чтения: " + e);
                return;
            }
            if (pcm == null) {
                say(mc, "Не удалось открыть " + song.getName());
                return;
            }
            buffer = AL10.alGenBuffers();
            AL10.alBufferData(buffer, channels.get(0) == 1 ? AL10.AL_FORMAT_MONO16 : AL10.AL_FORMAT_STEREO16, pcm, rate.get(0));
            LibCStdlib.free(pcm);
        }

        source = AL10.alGenSources();
        AL10.alSourcei(source, AL10.AL_SOURCE_RELATIVE, AL10.AL_TRUE);
        AL10.alSourcei(source, AL10.AL_LOOPING, AL10.AL_TRUE);
        AL10.alSourcei(source, AL10.AL_BUFFER, buffer);
        AL10.alSourcef(source, AL10.AL_GAIN, volume / 100f);
        AL10.alSourcePlay(source);
        say(mc, "Играет: " + song.getName());
    }

    @Override
    protected void onDisable(MinecraftClient mc) {
        if (source == 0) return;
        AL10.alSourceStop(source);
        AL10.alDeleteSources(source);
        AL10.alDeleteBuffers(buffer);
        source = buffer = 0;
    }

    private static void say(MinecraftClient mc, String text) {
        if (mc.player != null) mc.player.sendMessage(Text.literal(text), false);
    }
}
