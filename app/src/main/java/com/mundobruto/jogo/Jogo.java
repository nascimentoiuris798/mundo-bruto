package com.mundobruto.jogo;

import com.badlogic.gdx.*;
import com.badlogic.gdx.graphics.*;
import com.badlogic.gdx.graphics.g2d.*;
import com.badlogic.gdx.graphics.g3d.*;
import com.badlogic.gdx.graphics.g3d.attributes.*;
import com.badlogic.gdx.graphics.g3d.environment.DirectionalLight;
import com.badlogic.gdx.graphics.g3d.utils.*;
import com.badlogic.gdx.graphics.g3d.utils.shapebuilders.BoxShapeBuilder;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.*;
import com.badlogic.gdx.math.collision.Ray;
import java.util.*;

public class Jogo extends ApplicationAdapter {
    static final int R = 4, H = 36;
    static final long USE = VertexAttributes.Usage.Position | VertexAttributes.Usage.Normal | VertexAttributes.Usage.ColorPacked;
    static final float[][] COR = {{0,0,0},{.33f,.62f,.24f},{.47f,.32f,.19f},{.52f,.54f,.57f},{.38f,.26f,.15f},{.18f,.45f,.19f}};
    static final int[][] F = {{1,0,0,1,1,0,1,1,1,1,0,1},{0,0,1,0,1,1,0,1,0,0,0,0},{0,1,0,0,1,1,1,1,1,1,1,0},{0,0,0,1,0,0,1,0,1,0,0,1},{1,0,1,1,1,1,0,1,1,0,0,1},{0,0,0,0,1,0,1,1,0,1,0,0}};
    static final int[][] D = {{1,0,0},{-1,0,0},{0,1,0},{0,-1,0},{0,0,1},{0,0,-1}};
    static final float[] SOMBRA = {.82f,.7f,1f,.5f,.76f,.66f};
    static final String[] ARMAS = {"Pistola","Rifle","Espingarda","Foguete","Picareta","Bloco"};
    static final float[] ESPERA = {.35f,.1f,.8f,1.2f,.25f,.25f}, DANO = {2,1,1,12,0,0};
    // corredor, grandalhao, voador, chefao
    static final float[] VIDA = {4,16,5,90}, VEL = {3.6f,1.5f,2.8f,2f}, TAM = {.8f,1.6f,.9f,3f};

    static class Bicho { int tipo; float vida, mordida; Vector3 p = new Vector3(); ModelInstance m; }

    final HashMap<Long,ModelInstance> pedacos = new HashMap<>();
    final HashMap<Long,Integer> mudancas = new HashMap<>();
    final ArrayList<Bicho> bichos = new ArrayList<>();
    final Vector3 pos = new Vector3(8, 0, 8), dir = new Vector3();
    final int[] role = new int[5], alvo = new int[3], antes = new int[3];
    final float[] sx = new float[5], sy = new float[5];
    PerspectiveCamera cam; ModelBatch lote; Environment env; SpriteBatch sprites; ShapeRenderer formas; BitmapFont fonte; Material mat;
    Model[] modelos = new Model[4]; ModelInstance arma, explosao;
    float yaw, pitch, vy, vida = 100, espera, tempo = 15, proximo = 3, boom, aviso, mx, mz;
    int atual, abates; boolean chao, chefe, atirar, pular;

    @Override public void create() {
        cam = new PerspectiveCamera(72, Gdx.graphics.getWidth(), Gdx.graphics.getHeight());
        cam.near = .1f; cam.far = 70;
        lote = new ModelBatch(); sprites = new SpriteBatch(); formas = new ShapeRenderer(); fonte = new BitmapFont();
        mat = new Material(IntAttribute.createCullFace(GL20.GL_NONE));
        env = new Environment();
        env.set(new ColorAttribute(ColorAttribute.AmbientLight, .6f, .6f, .6f, 1));
        env.set(new ColorAttribute(ColorAttribute.Fog, .5f, .7f, .95f, 1));
        env.add(new DirectionalLight().set(.5f, .45f, .38f, -.5f, -.8f, -.3f));
        modelos[0] = bicho(new float[]{.35f,.55f,.25f}, false);
        modelos[1] = bicho(new float[]{.42f,.2f,.45f}, false);
        modelos[2] = bicho(new float[]{.65f,.15f,.15f}, true);
        modelos[3] = bicho(new float[]{.16f,.14f,.16f}, true);
        arma = new ModelInstance(cubo(.2f,.22f,.24f));
        explosao = new ModelInstance(cubo(1f,.55f,.1f));
        pos.y = altura(8, 8) + 1;
    }

    Model cubo(float r, float g, float b) {
        ModelBuilder mb = new ModelBuilder(); mb.begin();
        caixa(mb.part("c", GL20.GL_TRIANGLES, USE, mat), new float[]{r,g,b}, 1, 0, 0, 0, 1, 1, 1);
        return mb.end();
    }

    static void caixa(MeshPartBuilder p, float[] c, float k, float x, float y, float z, float w, float h, float d) {
        p.setColor(c[0]*k, c[1]*k, c[2]*k, 1);
        BoxShapeBuilder.build(p, x, y, z, w, h, d);
    }

    Model bicho(float[] c, boolean asas) {
        ModelBuilder mb = new ModelBuilder(); mb.begin();
        MeshPartBuilder p = mb.part("b", GL20.GL_TRIANGLES, USE, mat);
        caixa(p, c, 1, 0, .8f, 0, .8f, .8f, .5f);
        caixa(p, c, 1.25f, 0, 1.45f, .05f, .6f, .5f, .55f);
        for (int s = -1; s <= 1; s += 2) {
            caixa(p, c, .7f, s*.22f, .2f, 0, .25f, .4f, .3f);
            caixa(p, c, .85f, s*.52f, .85f, .15f, .2f, .25f, .7f);
            caixa(p, new float[]{1,.85f,.1f}, 1, s*.14f, 1.52f, .34f, .12f, .09f, .05f);
            caixa(p, new float[]{.85f,.82f,.7f}, 1, s*.22f, 1.78f, 0, .1f, .3f, .1f);
            if (asas) caixa(p, c, .55f, s*1f, 1.15f, -.2f, 1.2f, .7f, .08f);
        }
        return mb.end();
    }

    static long chave(int a, int b) { return ((long)a << 32) ^ (b & 0xffffffffL); }
    static long chave3(int x, int y, int z) { return ((long)(x & 0x3fffff) << 42) | ((long)(z & 0x3fffff) << 20) | y; }
    static int sorte(int x, int z) { int h = x*374761393 + z*668265263; h = (h ^ (h >>> 13)) * 1274126177; return (h ^ (h >>> 16)) & 0x7fffffff; }
    static int altura(int x, int z) {
        return (int)(14 + 4*Math.sin(x*.05) + 4*Math.cos(z*.043) + 2*Math.sin((x+z)*.13) + 3*Math.sin(x*.011)*Math.cos(z*.013));
    }

    int bloco(int x, int y, int z) {
        if (y < 0) return 3;
        if (y >= H) return 0;
        if (!mudancas.isEmpty()) { Integer m = mudancas.get(chave3(x, y, z)); if (m != null) return m; }
        int h = altura(x, z);
        if (y < h) return y < h-4 ? 3 : y < h-1 ? 2 : 1;
        if (y < h+8) for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) if (sorte(x+a, z+b) % 83 == 0) {
            int t = altura(x+a, z+b);
            if (a == 0 && b == 0 && y < t+4) return 4;
            if (y >= t+3 && y < t+6) return 5;
        }
        return 0;
    }

    void montar(int cx, int cz) {
        ModelBuilder mb = new ModelBuilder(); mb.begin();
        MeshPartBuilder p = mb.part("c", GL20.GL_TRIANGLES, USE, mat);
        for (int x = cx*16; x < cx*16+16; x++) for (int z = cz*16; z < cz*16+16; z++) for (int y = 0; y < H; y++) {
            int v = bloco(x, y, z);
            if (v == 0) continue;
            for (int f = 0; f < 6; f++) {
                if (bloco(x+D[f][0], y+D[f][1], z+D[f][2]) != 0) continue;
                float s = SOMBRA[f] * (.86f + sorte(x*31+y, z*17-y) % 14 / 100f);
                float[] c = COR[v == 1 && f != 2 ? 2 : v];
                p.setColor(c[0]*s, c[1]*s, c[2]*s, 1);
                int[] q = F[f];
                p.rect(x+q[0], y+q[1], z+q[2], x+q[3], y+q[4], z+q[5], x+q[6], y+q[7], z+q[8], x+q[9], y+q[10], z+q[11], D[f][0], D[f][1], D[f][2]);
            }
        }
        ModelInstance velho = pedacos.put(chave(cx, cz), new ModelInstance(mb.end()));
        if (velho != null) velho.model.dispose();
    }

    void carregar() {
        int px = MathUtils.floor(pos.x/16), pz = MathUtils.floor(pos.z/16), melhor = 999, bx = 0, bz = 0;
        for (int a = -R; a <= R; a++) for (int b = -R; b <= R; b++) {
            int d = a*a + b*b;
            if (d <= R*R && d < melhor && !pedacos.containsKey(chave(px+a, pz+b))) { melhor = d; bx = px+a; bz = pz+b; }
        }
        if (melhor < 999) montar(bx, bz);
        for (Iterator<Map.Entry<Long,ModelInstance>> it = pedacos.entrySet().iterator(); it.hasNext();) {
            Map.Entry<Long,ModelInstance> e = it.next();
            long k = e.getKey();
            if (Math.abs((int)(k >> 32) - px) > R+1 || Math.abs((int)k - pz) > R+1) { e.getValue().model.dispose(); it.remove(); }
        }
    }

    boolean bate(float x, float y, float z) {
        for (float a = -.3f; a < .4f; a += .6f) for (float b = -.3f; b < .4f; b += .6f) for (float c = 0; c < 1.8f; c += .85f)
            if (bloco(MathUtils.floor(x+a), MathUtils.floor(y+c), MathUtils.floor(z+b)) != 0) return true;
        return false;
    }

    float mira(Vector3 d, float max) {
        for (float t = 0; t < max; t += .05f) {
            int x = MathUtils.floor(cam.position.x+d.x*t), y = MathUtils.floor(cam.position.y+d.y*t), z = MathUtils.floor(cam.position.z+d.z*t);
            if (bloco(x, y, z) != 0) { alvo[0] = x; alvo[1] = y; alvo[2] = z; return t; }
            antes[0] = x; antes[1] = y; antes[2] = z;
        }
        return max;
    }

    Bicho acertou(Vector3 d, float max) {
        Ray raio = new Ray(cam.position, d);
        Bicho achado = null;
        Vector3 c = new Vector3();
        for (Bicho b : bichos) {
            c.set(b.p).add(0, TAM[b.tipo], 0);
            float dist = c.dst(cam.position);
            if (dist < max && Intersector.intersectRaySphere(raio, c, TAM[b.tipo]*.75f, null)) { max = dist; achado = b; }
        }
        return achado;
    }

    void ferir(Bicho b, float dano) {
        b.vida -= dano;
        if (b.vida <= 0 && bichos.remove(b)) abates++;
    }

    void mudar(int x, int y, int z, int v, HashSet<Long> sujos) {
        mudancas.put(chave3(x, y, z), v);
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) sujos.add(chave((x+a) >> 4, (z+b) >> 4));
    }

    void usar() {
        espera = ESPERA[atual];
        HashSet<Long> sujos = new HashSet<>();
        if (atual >= 4) {
            if (mira(cam.direction, 6) < 6) {
                if (atual == 4) { if (alvo[1] > 0) mudar(alvo[0], alvo[1], alvo[2], 0, sujos); }
                else {
                    mudar(antes[0], antes[1], antes[2], 2, sujos);
                    if (bate(pos.x, pos.y, pos.z)) mudancas.put(chave3(antes[0], antes[1], antes[2]), 0);
                }
            }
        } else if (atual == 3) {
            float t = mira(cam.direction, 45);
            Bicho b = acertou(cam.direction, t);
            if (b != null) t = b.p.dst(cam.position);
            Vector3 ponto = new Vector3(cam.direction).scl(t).add(cam.position);
            for (int a = -2; a <= 2; a++) for (int c = -2; c <= 2; c++) for (int e = -2; e <= 2; e++) {
                int y = MathUtils.floor(ponto.y)+c;
                if (a*a + c*c + e*e <= 5 && y > 0 && y < H) mudar(MathUtils.floor(ponto.x)+a, y, MathUtils.floor(ponto.z)+e, 0, sujos);
            }
            for (int i = bichos.size()-1; i >= 0; i--) if (bichos.get(i).p.dst(ponto) < 5) ferir(bichos.get(i), DANO[3]);
            explosao.transform.setToTranslation(ponto); boom = .25f;
        } else {
            int tiros = atual == 2 ? 8 : 1;
            for (int i = 0; i < tiros; i++) {
                Vector3 d = new Vector3(cam.direction);
                if (atual == 2) d.add(MathUtils.random(-.08f,.08f), MathUtils.random(-.08f,.08f), MathUtils.random(-.08f,.08f)).nor();
                Bicho b = acertou(d, mira(d, 40));
                if (b != null) ferir(b, DANO[atual]);
            }
            pitch += atual == 2 ? .05f : .008f;
            boom = 0;
        }
        for (long k : sujos) if (pedacos.containsKey(k)) montar((int)(k >> 32), (int)k);
    }

    void toques(int w, int h) {
        float r = h*.1f; atirar = pular = false; mx = mz = 0;
        for (int i = 0; i < 5; i++) {
            if (!Gdx.input.isTouched(i)) { role[i] = 0; continue; }
            float x = Gdx.input.getX(i), y = h - Gdx.input.getY(i);
            if (role[i] == 0) {
                if (Vector2.dst(x, y, w-r*1.6f, r*3.2f) < r*1.2f) role[i] = 3;
                else if (Vector2.dst(x, y, w-r*4f, r*1.4f) < r*1.2f) role[i] = 4;
                else if (Vector2.dst(x, y, w-r*1.4f, r*1.2f) < r) { role[i] = 5; atual = (atual+1) % ARMAS.length; }
                else role[i] = x < w/2 ? 1 : 2;
                sx[i] = x; sy[i] = y;
            }
            if (role[i] == 1) { mx = MathUtils.clamp((x-sx[i])/(r*.9f), -1, 1); mz = MathUtils.clamp((y-sy[i])/(r*.9f), -1, 1); }
            if (role[i] == 2) { yaw -= (x-sx[i])*2.6f/h; pitch = MathUtils.clamp(pitch + (y-sy[i])*2.6f/h, -1.45f, 1.45f); sx[i] = x; sy[i] = y; }
            if (role[i] == 3) atirar = true;
            if (role[i] == 4) pular = true;
        }
    }

    float solo(float x, float y, float z) {
        int i = Math.min(H-1, MathUtils.floor(y));
        while (i > 0 && bloco(MathUtils.floor(x), i, MathUtils.floor(z)) == 0) i--;
        return i+1;
    }

    void nascer(int tipo) {
        float a = MathUtils.random(MathUtils.PI2);
        Bicho b = new Bicho();
        b.tipo = tipo; b.vida = VIDA[tipo]; b.m = new ModelInstance(modelos[tipo]);
        b.p.set(pos.x + MathUtils.cos(a)*24, 0, pos.z + MathUtils.sin(a)*24);
        b.p.y = solo(b.p.x, H, b.p.z);
        bichos.add(b);
    }

    void atualizar(float dt, float luz) {
        float sin = MathUtils.sin(yaw), cos = MathUtils.cos(yaw), v = 5.5f*dt;
        float nx = pos.x + (sin*mz - cos*mx)*v, nz = pos.z + (cos*mz + sin*mx)*v;
        boolean parede = false;
        if (!bate(nx, pos.y, pos.z)) pos.x = nx; else parede = true;
        if (!bate(pos.x, pos.y, nz)) pos.z = nz; else parede = true;
        if (chao && (parede || pular)) vy = 7.8f;
        vy -= 22*dt;
        float ny = pos.y + vy*dt;
        chao = false;
        if (bate(pos.x, ny, pos.z)) { if (vy < 0) { chao = true; pos.y = MathUtils.floor(ny)+1; } vy = 0; } else pos.y = ny;

        boolean noite = luz < .3f;
        proximo -= dt;
        if (proximo <= 0) { proximo = noite ? 1.8f : 5; if (bichos.size() < (noite ? 12 : 5)) nascer(MathUtils.random(2)); }
        if (noite && !chefe) { chefe = true; nascer(3); aviso = 4; }
        if (!noite) chefe = false;

        for (Bicho b : bichos) {
            float dx = pos.x - b.p.x, dz = pos.z - b.p.z, d = (float)Math.sqrt(dx*dx + dz*dz), s = TAM[b.tipo], alcance = s*.6f + .6f;
            if (d > alcance) {
                float ex = b.p.x + dx/d*VEL[b.tipo]*dt, ez = b.p.z + dz/d*VEL[b.tipo]*dt;
                if (b.tipo >= 2 || solo(ex, b.p.y+2, ez) - b.p.y <= 1.3f) { b.p.x = ex; b.p.z = ez; }
            }
            float meta = b.tipo == 2 ? pos.y + (d > 4 ? 2.5f : 0) : solo(b.p.x, b.p.y + (b.tipo == 3 ? 4 : 1.3f), b.p.z);
            b.p.y += (meta - b.p.y) * Math.min(1, dt*(b.tipo == 2 ? 2 : 10));
            b.mordida -= dt;
            if (d <= alcance+.2f && Math.abs(pos.y - b.p.y) < s*1.8f && b.mordida <= 0) { b.mordida = 1; vida -= b.tipo == 3 ? 30 : b.tipo == 1 ? 18 : 8; }
            b.m.transform.setToTranslation(b.p).rotate(Vector3.Y, MathUtils.atan2(dx, dz)*MathUtils.radiansToDegrees).scale(s, s, s);
        }
        vida = Math.min(100, vida + dt*1.5f);
        if (vida <= 0) { vida = 100; bichos.clear(); aviso = -4; pos.y = solo(pos.x, H, pos.z); }
    }

    @Override public void render() {
        int w = Gdx.graphics.getWidth(), h = Gdx.graphics.getHeight();
        float dt = Math.min(.05f, Gdx.graphics.getDeltaTime());
        tempo += dt;
        float luz = MathUtils.clamp(MathUtils.sin(tempo/180*MathUtils.PI2)*2 + .4f, 0, 1);
        toques(w, h);
        atualizar(dt, luz);
        carregar();

        cam.viewportWidth = w; cam.viewportHeight = h;
        cam.position.set(pos.x, pos.y+1.6f, pos.z);
        cam.direction.set(MathUtils.sin(yaw)*MathUtils.cos(pitch), MathUtils.sin(pitch), MathUtils.cos(yaw)*MathUtils.cos(pitch));
        cam.up.set(0, 1, 0);
        cam.update();
        espera -= dt; boom -= dt;
        if (atirar && espera <= 0) usar();

        float cr = .04f+.5f*luz, cg = .05f+.68f*luz, cb = .12f+.82f*luz;
        ((ColorAttribute)env.get(ColorAttribute.Fog)).color.set(cr, cg, cb, 1);
        ((ColorAttribute)env.get(ColorAttribute.AmbientLight)).color.set(.25f+.4f*luz, .25f+.4f*luz, .32f+.33f*luz, 1);
        Gdx.gl.glViewport(0, 0, w, h);
        Gdx.gl.glClearColor(cr, cg, cb, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT | GL20.GL_DEPTH_BUFFER_BIT);

        lote.begin(cam);
        for (Map.Entry<Long,ModelInstance> e : pedacos.entrySet()) {
            long k = e.getKey();
            if (cam.frustum.boundsInFrustum((int)(k >> 32)*16+8, H/2f, (int)k*16+8, 8, H/2f, 8)) lote.render(e.getValue(), env);
        }
        for (Bicho b : bichos) lote.render(b.m, env);
        if (boom > 0) { explosao.transform.getTranslation(dir); explosao.transform.setToTranslation(dir).scl(5*(1-boom*2)); lote.render(explosao); }
        lote.end();

        Gdx.gl.glClear(GL20.GL_DEPTH_BUFFER_BIT);
        dir.set(cam.direction).scl(.6f).add(cam.position).add(-MathUtils.cos(yaw)*.25f, -.22f, MathUtils.sin(yaw)*.25f);
        float comp = atual == 1 ? .55f : atual == 3 ? .6f : atual == 2 ? .45f : .25f, larg = atual >= 3 ? .14f : .08f;
        arma.transform.setToTranslation(dir).rotate(Vector3.Y, yaw*MathUtils.radiansToDegrees).rotate(Vector3.X, -pitch*MathUtils.radiansToDegrees).scale(larg, larg, comp);
        lote.begin(cam); lote.render(arma, env); lote.end();

        float r = h*.1f;
        formas.getProjectionMatrix().setToOrtho2D(0, 0, w, h); formas.updateMatrices();
        Gdx.gl.glEnable(GL20.GL_BLEND);
        formas.begin(ShapeRenderer.ShapeType.Filled);
        formas.setColor(0, 0, 0, .4f);
        formas.circle(w-r*4f, r*1.4f, r); formas.circle(w-r*1.4f, r*1.2f, r*.85f);
        formas.setColor(.75f, .2f, .12f, .6f); formas.circle(w-r*1.6f, r*3.2f, r*1.1f);
        formas.setColor(0, 0, 0, .5f); formas.rect(20, h-40, h*.5f, 20);
        formas.setColor(.85f, .22f, .18f, 1); formas.rect(20, h-40, h*.5f*vida/100, 20);
        formas.setColor(1, 1, 1, 1); formas.rect(w/2f-12, h/2f-2, 24, 4); formas.rect(w/2f-2, h/2f-12, 4, 24);
        formas.end();

        sprites.getProjectionMatrix().setToOrtho2D(0, 0, w, h);
        sprites.begin();
        fonte.getData().setScale(h/380f);
        fonte.draw(sprites, ARMAS[atual] + "   Abates: " + abates, 20, h-55);
        fonte.draw(sprites, "Atirar", w-r*2.2f, r*3.4f);
        fonte.draw(sprites, "Pular", w-r*4.5f, r*1.6f);
        fonte.draw(sprites, "Trocar", w-r*2.1f, r*1.4f);
        aviso = aviso > 0 ? Math.max(0, aviso-dt) : Math.min(0, aviso+dt);
        if (aviso != 0) fonte.draw(sprites, aviso > 0 ? "O CHEFAO APARECEU!" : "Voce caiu! Voltando...", w*.34f, h*.72f);
        sprites.end();
    }
}
