#version 150

// Cielo morado de noche (el de la supernova, sin nubes): la nebulosa se hornea UNA vez en una textura (Mode 0) y cada fotograma
// solo se lee esa textura (Mode 1) y se le suman las estrellas (baratas, parpadean en vivo) y la luna.

uniform sampler2D Sampler0;
uniform float Mode;        // 0 = hornear la nebulosa, 1 = dibujar el cielo
uniform float Time;        // segundos (parpadeo de las estrellas)
uniform float Alpha;       // 0 de día, 1 de noche cerrada
uniform vec3 MoonDir;      // dirección (mundo) de la luna
uniform float MoonPhase;   // fase de la luna: 0 llena ... 4 nueva

in vec4 vColor;
in vec2 vUV;
in vec3 vPos;

out vec4 fragColor;

// dirección en la esfera a partir de los ángulos (UV = longitud / colatitud)
vec3 dirUV(vec2 uv) {
    float a = uv.y * 3.14159265;
    float b = uv.x * 6.2831853;
    return vec3(sin(a) * cos(b), cos(a), sin(a) * sin(b));
}

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float noise(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(hash(i + vec3(0.0, 0.0, 0.0)), hash(i + vec3(1.0, 0.0, 0.0)), f.x),
            mix(hash(i + vec3(0.0, 1.0, 0.0)), hash(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
        mix(mix(hash(i + vec3(0.0, 0.0, 1.0)), hash(i + vec3(1.0, 0.0, 1.0)), f.x),
            mix(hash(i + vec3(0.0, 1.0, 1.0)), hash(i + vec3(1.0, 1.0, 1.0)), f.x), f.y),
        f.z);
}

float fbm(vec3 p) {
    float a = 0.5;
    float s = 0.0;
    for (int i = 0; i < 5; i++) {
        s += a * noise(p);
        p = p * 2.02 + vec3(13.1, 7.7, 3.3);
        a *= 0.5;
    }
    return s;
}

float fbm3(vec3 p) {
    float a = 0.5;
    float s = 0.0;
    for (int i = 0; i < 3; i++) {
        s += a * noise(p);
        p = p * 2.02 + vec3(13.1, 7.7, 3.3);
        a *= 0.5;
    }
    return s;
}

vec3 h33(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.xxy + p.yxx) * p.zyx);
}

// estrellas grandes que parpadean: naranjas y azuladas, casi todas diminutas y muy pocas más grandes
vec3 estrellasExtra(vec3 d) {
    vec3 acc = vec3(0.0);
    for (int k = 0; k < 2; k++) {
        float esc = (k == 0) ? 85.0 : 150.0;
        vec3 p = (d + float(k) * vec3(0.31, 0.17, 0.53)) * esc;
        vec3 c = floor(p);
        vec3 r = h33(c + float(k) * 17.0);
        if (r.x > 0.16) continue;
        vec3 sitio = c + 0.3 + 0.4 * h33(c + 7.13);
        float dist = length(p - sitio);
        float grande = r.y * r.y * r.y;
        float t = 0.075 + 0.11 * grande;
        float nucleo = exp(-dist * dist / (t * t));
        float velo = 0.10 * exp(-dist / (t * 3.0)) * smoothstep(0.55, 0.30, dist) * grande;
        float parp = 0.70 + 0.30 * sin(Time * (1.2 + r.z * 3.5) + r.y * 40.0);
        vec3 color = mix(vec3(1.0, 0.72, 0.52), vec3(0.80, 0.86, 1.0), r.z);
        acc += color * (nucleo + velo) * parp * (0.25 + 1.1 * grande);
    }
    return acc;
}

// el cielo de noche de la supernova: degradado magenta oscuro, bruma rosa y nebulosa violeta (sin nubes ni estrellas)
vec3 nebulosa(vec3 d) {
    float h = d.y;
    float hc = abs(h);
    vec3 col = mix(vec3(0.34, 0.09, 0.22), vec3(0.19, 0.06, 0.19), smoothstep(0.0, 0.30, hc));
    col = mix(col, vec3(0.06, 0.03, 0.11), smoothstep(0.25, 0.85, hc));

    float bru = fbm3(d * 2.2 + vec3(5.0, 1.0, 0.0));
    col += vec3(0.50, 0.10, 0.30) * smoothstep(0.38, 0.80, bru) * (1.0 - smoothstep(0.1, 0.8, hc)) * 0.9;

    vec3 w1 = vec3(fbm3(d * 2.0), fbm3(d * 2.0 + vec3(4.1, 0.0, 1.7)), fbm3(d * 2.0 + vec3(8.3, 2.9, 0.0)));
    vec3 q = d * vec3(3.0, 5.5, 3.0) + (w1 - 0.5) * 3.2;
    float f1 = fbm(q);
    float f2 = fbm(q * 2.1 + vec3(3.3, 0.0, 7.1) + (w1 - 0.5) * 2.0);
    float wisp = pow(clamp((f1 - 0.33) * 2.4, 0.0, 1.0), 2.2);
    float fil = pow(clamp((f2 - 0.40) * 2.4, 0.0, 1.0), 2.5);
    float curt = wisp * (0.45 + 0.9 * fil) * (1.0 - 0.4 * smoothstep(0.55, 0.95, h));
    vec3 fuego = mix(vec3(0.46, 0.08, 0.26), vec3(0.85, 0.22, 0.46), clamp(fil * 1.2, 0.0, 1.0));
    col += fuego * curt * 0.75;
    float vio = smoothstep(0.45, 0.85, fbm3(d * 1.7 + vec3(2.0, 9.0, 4.0)));
    col += vec3(0.20, 0.09, 0.34) * vio * smoothstep(0.1, 0.7, hc) * 0.8;
    return col;
}

// estrellas pequeñas y nítidas por todo el cielo (las mismas de la supernova, de noche cerrada)
vec3 estrellas(vec3 d) {
    vec3 g = d * 210.0;
    vec3 id = floor(g);
    vec3 off = (vec3(hash(id + 1.3), hash(id + 7.1), hash(id + 3.7)) - 0.5) * 0.6;
    float hs = hash(id);
    float dd = length(fract(g) - 0.5 - off);
    float star = step(0.90, hs) * (1.0 - smoothstep(0.0, 0.20, dd)) * (0.55 + 0.45 * sin(Time * 1.6 + hs * 60.0));
    star *= 1.8;
    float tam = step(0.985, hs);
    vec3 c = mix(vec3(0.85, 0.88, 1.0), vec3(1.0, 0.82, 0.92), fract(hs * 31.0)) * star * (0.85 + 1.2 * tam);
    return c + estrellasExtra(d);
}

// la luna con su fase (en el mismo sitio que la de Minecraft, para que la Maldición de la Luna se vea igual)
// devuelve (color del disco, cuánto tapa) y el brillo suave de alrededor en halo
vec4 luna(vec3 d, out vec3 halo) {
    halo = vec3(0.0);
    vec3 m = normalize(MoonDir);
    float c = dot(d, m);
    if (c < 0.8) return vec4(0.0);
    float ang = acos(clamp(c, -1.0, 1.0));
    float R = 0.085;
    float luzFase = 0.25 + 0.75 * (0.5 + 0.5 * cos(MoonPhase * 0.785398));
    halo = vec3(0.62, 0.42, 0.78) * exp(-ang * 11.0) * 0.30 * luzFase;
    vec3 up = abs(m.y) > 0.95 ? vec3(1.0, 0.0, 0.0) : vec3(0.0, 1.0, 0.0);
    vec3 e1 = normalize(cross(m, up));
    vec3 e2 = cross(e1, m);
    vec3 p = d - m * c;
    vec2 q = vec2(dot(p, e1), dot(p, e2)) / R;
    float r2 = dot(q, q);
    if (r2 >= 1.0) return vec4(0.0);
    float borde = 1.0 - smoothstep(0.90, 1.0, sqrt(r2));
    vec3 n = vec3(q, sqrt(1.0 - r2));
    float psi = MoonPhase * 0.785398;
    vec3 L = vec3(sin(psi), 0.0, cos(psi));
    float lit = smoothstep(-0.06, 0.14, dot(n, L));
    float cr = 0.80 + 0.20 * noise(vec3(q * 3.2, 1.7)) + 0.10 * (noise(vec3(q * 8.0, 5.0)) - 0.5);
    vec3 base = vec3(1.0, 0.96, 0.88) * cr;
    vec3 col = mix(vec3(0.05, 0.035, 0.08), base, lit);
    return vec4(col, borde);
}

void main() {
    vec3 d = dirUV(vUV);
    if (Mode < 0.5) {
        fragColor = vec4(nebulosa(d), 1.0);
        return;
    }
    vec3 col = texture(Sampler0, vUV).rgb;
    vec3 halo;
    vec4 l = luna(d, halo);
    col += halo;
    col += estrellas(d) * (1.0 - l.a);
    col = mix(col, l.rgb, l.a);
    col += (hash(vec3(gl_FragCoord.xy, Time * 10.0)) - 0.5) / 128.0;    // un poco de grano: sin franjas en los degradados oscuros
    fragColor = vec4(col, Alpha);
}
