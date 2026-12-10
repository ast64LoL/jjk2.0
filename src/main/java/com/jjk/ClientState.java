package com.jjk;

/** Данные, которые сервер присылает клиенту для отрисовки интерфейса. */
public final class ClientState {
    private ClientState() {}

    public static Technique technique;
    public static float energy;
    public static int[] cooldowns = new int[0];
}
