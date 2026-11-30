package com.paulorchard.islandcraft.movementofarrakis.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;

/** The approved clips, read from {@value #RESOURCE} inside the jar. Retune by editing that file. */
public record Clips(Clip rise, Clip hang, Clip pull, Clip direct) {
    public static final String RESOURCE = "/data/islandcraft_movementofarrakis/movement/clips.json";

    private static final String[] PARTS = {"head", "body", "rightArm", "leftArm", "rightLeg", "leftLeg"};
    private static volatile Clips instance;

    public static Clips get() {
        Clips c = instance;
        if (c == null) {
            try (InputStream in = Clips.class.getResourceAsStream(RESOURCE)) {
                if (in == null) throw new IllegalStateException("Missing " + RESOURCE);
                instance = c = parse(new InputStreamReader(in, StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new IllegalStateException("Cannot read " + RESOURCE, e);
            }
        }
        return c;
    }

    static Clips parse(Reader reader) {
        JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
        return new Clips(clip(root.getAsJsonObject("rise")), clip(root.getAsJsonObject("hang")),
                clip(root.getAsJsonObject("pull")), clip(root.getAsJsonObject("direct")));
    }

    private static Clip clip(JsonObject json) {
        JsonArray keys = json.getAsJsonArray("keys");
        int n = keys.size();
        double[] times = new double[n];
        String[] names = new String[n];
        double[][] channels = new double[Pose.CHANNELS][n];
        for (int k = 0; k < n; k++) {
            JsonObject key = keys.get(k).getAsJsonObject();
            times[k] = key.get("t").getAsDouble();
            names[k] = key.get("name").getAsString();
            JsonObject pose = key.getAsJsonObject("pose");
            channels[Pose.UP][k] = pose.get("up").getAsDouble();
            channels[Pose.GAP][k] = pose.get("gap").getAsDouble();
            channels[Pose.LEAN][k] = pose.get("lean").getAsDouble();
            for (int p = 0; p < PARTS.length; p++) {
                JsonArray rot = pose.getAsJsonArray(PARTS[p]);
                for (int a = 0; a < 3; a++) channels[Pose.HEAD + p * 3 + a][k] = rot.get(a).getAsDouble();
            }
        }
        return new Clip(json.get("dur").getAsDouble(), json.get("loop").getAsBoolean(), names, times, channels);
    }
}
