package com.mundobruto.jogo;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Application;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3ApplicationConfiguration;
import com.badlogic.gdx.math.MathUtils;

public class JogoPC extends Mundo {
    public static void main(String[] args) {
        Lwjgl3ApplicationConfiguration c = new Lwjgl3ApplicationConfiguration();
        c.setTitle("Mundo Bruto");
        c.setWindowedMode(1280, 720);
        new Lwjgl3Application(new JogoPC(), c);
    }

    @Override
    void toques(int w, int h) {
        Input in = Gdx.input;
        if (in.isKeyJustPressed(Input.Keys.ESCAPE)) in.setCursorCatched(false);
        if (in.justTouched()) in.setCursorCatched(true);
        mx = (in.isKeyPressed(Input.Keys.D) ? 1 : 0) - (in.isKeyPressed(Input.Keys.A) ? 1 : 0);
        mz = (in.isKeyPressed(Input.Keys.W) ? 1 : 0) - (in.isKeyPressed(Input.Keys.S) ? 1 : 0);
        pular = in.isKeyPressed(Input.Keys.SPACE);
        atirar = in.isCursorCatched() && in.isButtonPressed(Input.Buttons.LEFT);
        for (int i = 0; i < ARMAS.length; i++) if (in.isKeyJustPressed(Input.Keys.NUM_1 + i)) atual = i;
        if (in.isCursorCatched()) {
            yaw -= in.getDeltaX() * .003f;
            pitch = MathUtils.clamp(pitch - in.getDeltaY() * .003f, -1.45f, 1.45f);
        }
    }
}
