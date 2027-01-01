package com.mundobruto.jogo;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.*;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder;
import com.badlogic.gdx.graphics.g3d.utils.MeshPartBuilder.VertexInfo;
import com.badlogic.gdx.graphics.g3d.utils.ModelBuilder;
import com.badlogic.gdx.graphics.glutils.PixmapTextureData;
import com.badlogic.gdx.math.MathUtils;
import java.util.ArrayList;
import java.util.HashSet;

public class Mundo extends Jogo {
    static final int AGUA = 6, AREIA = 7, NEVE = 8, CAIXA = 9, MAR = 12;
    // texturas: grama, lado da grama, terra, pedra, madeira, folha, agua, areia, neve, caixa, nuvem
    static final int[] BASE = {0x5aa832,0x7a5233,0x7a5233,0x81868e,0x634429,0x2f7d34,0x2f7fd6,0xdcc98a,0xeef4fb,0xe0a422,0xffffff};
    final boolean[] tem = {false,false,false,false,true,true};
    final int[] cacheH = new int[65536];
    final long[] cacheK = new long[65536];
    final VertexInfo[] q = {new VertexInfo(), new VertexInfo(), new VertexInfo(), new VertexInfo()};
    Material opaco, claro;

    @Override
    public void create() {
        super.create();
        Pixmap pm = new Pixmap(512, 32, Pixmap.Format.RGBA8888);
        for (int t = 0; t < BASE.length; t++) for (int x = 0; x < 32; x++) for (int y = 0; y < 32; y++) {
            int c = BASE[t];
            float n = .86f + sorte(x/2 + t*50, y/2) % 100 * .0019f + sorte(x/8 + t*9, y/8 + 3) % 100 * .001f;
            if (t == 1 && y < 6 + sorte(x/2, 7) % 7) c = BASE[0];
            if (t == 3 && sorte(x/5 + (y/7)*3, y/3) % 8 == 0) n *= .72f;
            if (t == 4 && (x + sorte(x, y/9) % 2) % 7 < 2) n *= .65f;
            if (t == 5 && sorte(x/3 + 77, y/3) % 4 == 0) n *= .55f;
            if (t == 6 && (y + (int)(3*MathUtils.sin(x*.4f)) + 3) % 11 == 0) n *= 1.35f;
            if (t == 9 && (x < 4 || x > 27 || y < 4 || y > 27 || Math.abs(x-y) < 3)) c = 0x6b430f;
            if (t == 10) n = 1;
            pm.drawPixel(x + t*32, y, Color.rgba8888(MathUtils.clamp(((c>>16)&255)*n/255f, 0, 1), MathUtils.clamp(((c>>8)&255)*n/255f, 0, 1), MathUtils.clamp((c&255)*n/255f, 0, 1), 1));
        }
        Texture tex = new Texture(new PixmapTextureData(pm, pm.getFormat(), false, false, true));
        tex.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        opaco = new Material(TextureAttribute.createDiffuse(tex), IntAttribute.createCullFace(0));
        claro = new Material(TextureAttribute.createDiffuse(tex), IntAttribute.createCullFace(0), new BlendingAttribute(.72f));
        atual = 4;
        proximo = 30;
        pos.y = solo(8, H, 8) + .5f;
    }

    int relevo(int x, int z) {
        int i = ((x & 255) << 8) | (z & 255);
        long k = chave(x, z) ^ 0x5555555555555555L;
        if (cacheK[i] == k) return cacheH[i];
        double m = Math.max(0, Math.sin(x*.021-1.2)*Math.sin(z*.017+1));
        double h = 15 + 3*Math.sin(x*.045) + 3*Math.cos(z*.038) + 1.5*Math.sin((x+z)*.11) + Math.sin(x*.27)*Math.cos(z*.23)
            + 16*m*m - 6*Math.max(0, Math.sin(x*.031+2)*Math.cos(z*.027+.4));
        cacheK[i] = k;
        return cacheH[i] = (int)Math.min(h, 30);
    }

    @Override
    int bloco(int x, int y, int z) {
        if (y < 0) return 3;
        if (y >= H) return 0;
        if (!mudancas.isEmpty()) { Integer m = mudancas.get(chave3(x, y, z)); if (m != null) return m; }
        int h = relevo(x, z);
        if (x == 8 && z == 13 && y == h) return CAIXA;
        double clima = Math.sin(x*.009+.5) + Math.cos(z*.007+1.4);
        if (y < h) {
            if (y < h-4) return 3;
            if (h <= MAR+1 || clima > 1.3) return AREIA;
            if (y < h-1) return 2;
            return h >= 24 || clima < -1.1 ? NEVE : 1;
        }
        if (y < MAR) return AGUA;
        if (y == h && h > MAR && sorte(x*3, z*7) % 900 == 0) return CAIXA;
        if (y < h+12 && clima <= 1.3) for (int a = -2; a <= 2; a++) for (int b = -2; b <= 2; b++) if (sorte(x+a, z+b) % 131 == 0) {
            int t = relevo(x+a, z+b), dy = y - t;
            if (t <= MAR+1 || t >= 26) continue;
            boolean pinho = clima < -.2;
            if (a == 0 && b == 0 && dy >= 0 && dy < (pinho ? 3 : 5)) return 4;
            if (pinho ? dy >= 2 && dy < 8 && Math.abs(a)+Math.abs(b) <= (8-dy)/2 : dy >= 3 && a*a + b*b + (dy-5)*(dy-5) <= 5) return 5;
        }
        return 0;
    }

    int duro(int x, int y, int z) { int v = bloco(x, y, z); return v != 0 && v != AGUA ? 1 : 0; }

    // face com textura e sombra nos cantos
    void face(MeshPartBuilder p, int x, int y, int z, int f, int tile, boolean sombra, float baixa) {
        int[] c = F[f], d = D[f];
        for (int i = 0; i < 4; i++) {
            int ox = c[i*3], oy = c[i*3+1], oz = c[i*3+2];
            float s = SOMBRA[f];
            if (sombra) {
                int ex = d[0] == 0 ? ox*2-1 : 0, ey = d[1] == 0 ? oy*2-1 : 0, ez = d[2] == 0 ? oz*2-1 : 0;
                int bx = x+d[0], by = y+d[1], bz = z+d[2];
                int n = duro(bx + (d[0] == 0 ? ex : 0), by + (d[0] != 0 ? ey : 0), bz)
                    + duro(bx, by + (d[2] != 0 ? ey : 0), bz + (d[2] == 0 ? ez : 0))
                    + duro(bx+ex, by+ey, bz+ez);
                s *= 1 - .16f*n;
            }
            float u = d[0] != 0 ? oz : ox, w = d[1] != 0 ? oz : 1-oy;
            q[i].setPos(x+ox, y+oy-baixa, z+oz).setNor(d[0], d[1], d[2]).setCol(s, s, s, 1).setUV((tile + .02f + u*.96f)/16f, .02f + w*.96f);
        }
        p.rect(q[0], q[1], q[2], q[3]);
    }

    @Override
    void montar(int cx, int cz) {
        ModelBuilder mb = new ModelBuilder();
        mb.begin();
        long uso = USE | VertexAttributes.Usage.TextureCoordinates;
        MeshPartBuilder p = mb.part("s", GL20.GL_TRIANGLES, uso, opaco);
        ArrayList<int[]> agua = new ArrayList<>();
        for (int x = cx*16; x < cx*16+16; x++) for (int z = cz*16; z < cz*16+16; z++) for (int y = 0; y < H; y++) {
            int v = bloco(x, y, z);
            if (v == 0) continue;
            if (v == AGUA) { if (bloco(x, y+1, z) == 0) agua.add(new int[]{x, y, z}); continue; }
            for (int f = 0; f < 6; f++) {
                if (duro(x+D[f][0], y+D[f][1], z+D[f][2]) == 1) continue;
                int tile = v == 1 ? (f == 2 ? 0 : f == 3 ? 2 : 1) : v == AREIA ? 7 : v == NEVE ? 8 : v == CAIXA ? 9 : v;
                face(p, x, y, z, f, tile, true, 0);
            }
        }
        boolean nuvem = sorte(cx >> 1, cz >> 1) % 4 == 0;
        if (nuvem || !agua.isEmpty()) {
            p = mb.part("a", GL20.GL_TRIANGLES, uso, claro);
            for (int[] a : agua) face(p, a[0], a[1], a[2], 2, 6, false, .15f);
            if (nuvem) {
                for (int i = 0; i < 4; i++) q[i].setPos(cx*16 + F[2][i*3]*16, 44, cz*16 + F[2][i*3+2]*16).setNor(0, 1, 0).setCol(1, 1, 1, 1).setUV(10.5f/16f, .5f);
                p.rect(q[0], q[1], q[2], q[3]);
            }
        }
        ModelInstance velho = pedacos.put(chave(cx, cz), new ModelInstance(mb.end()));
        if (velho != null) velho.model.dispose();
    }

    @Override
    boolean bate(float x, float y, float z) {
        for (float a = -.3f; a < .4f; a += .6f) for (float b = -.3f; b < .4f; b += .6f) for (float c = 0; c < 1.8f; c += .85f)
            if (duro(MathUtils.floor(x+a), MathUtils.floor(y+c), MathUtils.floor(z+b)) == 1) return true;
        return false;
    }

    @Override
    void atualizar(float dt, float luz) {
        super.atualizar(dt, luz);
        if (bloco(MathUtils.floor(pos.x), MathUtils.floor(pos.y+.3f), MathUtils.floor(pos.z)) == AGUA) {
            vy = Math.max(vy, -2);
            if (pular || mz > .2f) vy = 3.5f;
        }
        while (!tem[atual]) atual = (atual+1) % ARMAS.length;
    }

    @Override
    void usar() {
        if (atual == 4) {
            Bicho b = acertou(cam.direction, 3.5f);
            if (b != null) { espera = .35f; ferir(b, 1.5f); return; }
        }
        float alcance = atual == 4 ? 6 : 14;
        if (atual != 5 && mira(cam.direction, alcance) < alcance && bloco(alvo[0], alvo[1], alvo[2]) == CAIXA) {
            HashSet<Long> sujos = new HashSet<>();
            mudar(alvo[0], alvo[1], alvo[2], 0, sujos);
            for (long k : sujos) if (pedacos.containsKey(k)) montar((int)(k >> 32), (int)k);
            espera = .5f;
            vida = 100;
            for (int i = 0; i < 4; i++) if (!tem[i]) { tem[i] = true; atual = i; break; }
            return;
        }
        super.usar();
    }

    @Override
    public void render() {
        super.render();
        if (!tem[0]) {
            sprites.begin();
            fonte.draw(sprites, "Quebre a caixa dourada para ganhar uma arma", Gdx.graphics.getWidth()*.25f, Gdx.graphics.getHeight()*.85f);
            sprites.end();
        }
    }
}
