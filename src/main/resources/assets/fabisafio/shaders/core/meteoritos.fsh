#version 150

// Código generado por Claude (Anthropic).
// Código generado por Claude (Anthropic).
// Los meteoritos y su cielo rojo volcánico (Fabisafío; Calidad = baja/media/alta). Modos que se usan:
//  0 cielo, 2 resplandor de la cabeza, 6 color plano, 7 onda expansiva, 8 bola de fuego, 9 humo y bocanadas, 12 bola de roca, 15 chispa
// (los demás de abajo ya no se dibujan). Modo:
//  0 cielo: malva -> carmesí con humo -> polvo naranja de los impactos (vPos = dirección de la vista), medido del video
//  1 cabeza del meteorito: esfera de lava (corteza negra con grietas rojas y naranjas, como la supernova pero volcánica) con borde ardiente
//  2 resplandor: núcleo blanco amarillo, halo naranja y el anillo fino brillante que se ve en los videos (se suma)
//  3 estela de fuego: blanca pegada al meteorito, luego amarilla, naranja y roja (se suma); vUV.x = 0 en la cabeza, 1 en la cola
//  4 estela de humo oscuro (se mezcla)
//  5 bocanadas del impacto (vColor.r = tono, vColor.g = semilla, vColor.b = fuego, vColor.a = cuánto queda)
//  6 color plano
//  7 onda expansiva sobre el suelo (vUV.y = 0 dentro .. 1 fuera del anillo)
//  8 bola de fuego del impacto (se suma)
//  12/13/14 MALLAS 3D: bola de roca, estela exterior (cáscara) y estela interior (embudo); la normal viaja en vColor.rgb, uv = (largo, vuelta)
//  9 humo volumétrico (estela y nube del impacto): vColor.r = calor (brasa naranja por dentro), g = semilla, b = oscuridad (0 polvo ámbar, 1 hollín), a = opacidad

uniform float Modo;
uniform vec3 CamPos;  // altura de la cámara (x, z = 0: solo importa la altura para el paralaje de las nubes)
uniform vec4 HumoA;   // modo 16: xyz = donde empieza la estela (la cabeza) respecto a la cámara, w = largo
uniform vec4 HumoB;   // xyz = hacia dónde se va la cola (unitario), w = radio del meteorito
uniform vec4 HumoC;   // x = opacidad general, y = semilla, z = edad (s) de una estela que ya no tiene meteorito
uniform float Tiempo;
uniform float Semilla;
uniform float Fuerza;
uniform float Avance;
uniform float Polvo;
uniform float Calidad;   // 0 baja, 1 media, 2 alta

in vec4 vColor;
in vec2 vUV;
in vec3 vPos;
out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * 0.3183099 + 0.1);
    p *= 17.0;
    return fract(p.x * p.y * p.z * (p.x + p.y + p.z));
}

float ruido(vec3 x) {
    vec3 i = floor(x);
    vec3 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 5; i++) {
        s += a * ruido(p);
        p = p * 2.07 + vec3(5.3, 9.1, 2.7);
        a *= 0.5;
    }
    return s;
}

float fbm3(vec3 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 3; i++) {
        s += a * ruido(p);
        p = p * 2.03 + vec3(5.3, 9.1, 2.7);
        a *= 0.5;
    }
    return s;
}

float fbm2(vec3 p) {
    float a = 0.5, s = 0.0;
    for (int i = 0; i < 2; i++) {
        s += a * ruido(p);
        p = p * 2.03 + vec3(5.3, 9.1, 2.7);
        a *= 0.5;
    }
    return s / 0.75;
}

// ------------------------------------------------------------------ cielo con profundidad
// Fase 0 -> 1 (Avance en segundos): del cielo malva apagado al carmesí oscuro de tormenta; con los impactos (Polvo 0..1) el aire se llena de
// polvo naranja-marrón. Capas: degradado de fondo (ciruela oscuro arriba, carmesí, brasa en el horizonte), velos altos y finos, y un banco de
// nubes de tormenta bajo con luz por los bordes (se aclara el lado que mira al horizonte, como en el video), bruma del horizonte y destellos.

// Bancos de nubes VOLUMÉTRICAS: una losa de nube a unos 150-300 bloques de altura que se recorre con rayos desde la cámara
// (con paralaje real: si subes o bajas las nubes cambian de perspectiva), iluminada desde abajo por la luz del horizonte y los fuegos.
vec4 nubesVol(vec3 d, float fase, float tmax) {
    if (d.y < 0.012 || Calidad < 0.5) { return vec4(0.0); }
    float y0 = 150.0;
    float y1 = 300.0;
    float ta = (y0 - CamPos.y) / d.y;
    float tb = (y1 - CamPos.y) / d.y;
    ta = max(ta, 0.0);
    tb = min(tb, min(4200.0, tmax));
    if (tb <= ta) { return vec4(0.0); }
    int N = Calidad > 1.5 ? 6 : 3;
    float dt = (tb - ta) / float(N);
    float jit = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float tt = ta + dt * jit;
    vec3 luzDir = normalize(vec3(0.35, -0.45, 0.25));
    vec3 acum = vec3(0.0);
    float Tr = 1.0;
    for (int i = 0; i < 6; i++) {
        if (i >= N) { break; }
        vec3 p = vec3(0.0, CamPos.y, 0.0) + d * tt;
        float hh = clamp((p.y - y0) / (y1 - y0), 0.0, 1.0);
        vec3 q = vec3(p.x * 0.0038 - Tiempo * 0.010, p.y * 0.0075, p.z * 0.0038 + Tiempo * 0.005);
        float n = fbm3(q);
        float perfil = smoothstep(0.0, 0.18, hh) * (1.0 - smoothstep(0.55, 1.0, hh));
        float dn = smoothstep(0.42, 0.74, n + (perfil - 0.5) * 0.30) * perfil;
        if (dn > 0.01) {
            vec3 q2 = q + luzDir * 0.07;
            float n2 = fbm3(q2);
            float d2 = smoothstep(0.42, 0.74, n2 + (perfil - 0.5) * 0.30);
            float luz = exp(-d2 * 2.0);
            vec3 sombra = vec3(0.095, 0.008, 0.012);
            vec3 claro = mix(vec3(0.82, 0.20, 0.16), vec3(1.00, 0.20, 0.07), fase);
            vec3 c = mix(sombra, claro, clamp(luz * (0.45 + 0.55 * (1.0 - hh)), 0.0, 1.0));
            c += vec3(0.30, 0.09, 0.03) * pow(luz, 2.0) * 0.6 * fase;     // borde de brasa
            float al = 1.0 - exp(-dn * dt * 0.028);
            acum += Tr * al * c;
            Tr *= 1.0 - al;
            if (Tr < 0.04) { break; }
        }
        tt += dt;
    }
    // lo lejano se funde con la bruma del horizonte
    float lejos = 1.0 - exp(-ta * 0.00055);
    return vec4(acum / max(1.0 - Tr, 1e-3), (1.0 - Tr) * (1.0 - 0.7 * lejos));
}

vec3 cielo(vec3 d) {
    float h = d.y;
    float ah = clamp(h, 0.0, 1.0);
    float t = Tiempo;
    float fase = smoothstep(0.0, 1.0, clamp((Avance - 3.0) / 11.0, 0.0, 1.0));

    // 0) degradado de fondo: no es un rojo uniforme; arriba casi ciruela-negro, en medio carmesí, abajo brasa
    vec3 zen = mix(vec3(0.34, 0.05, 0.08), vec3(0.120, 0.000, 0.020), fase);
    vec3 med = mix(vec3(0.58, 0.09, 0.10), vec3(0.520, 0.035, 0.030), fase);
    vec3 hor = mix(vec3(0.88, 0.15, 0.10), vec3(0.880, 0.090, 0.040), fase);
    vec3 base = mix(hor, med, smoothstep(0.0, 0.22, ah));
    base = mix(base, zen, smoothstep(0.18, 0.88, ah));

    // 1) velos altos: tiras finas y largas hacia el cénit, claras por abajo
    vec2 qa = d.xz / (max(h, 0.0) + 0.85) * 1.5 + vec2(t * 0.010, t * 0.004);
    float va = Calidad > 0.5 ? fbm2(vec3(qa * vec2(0.9, 2.6), 3.0)) : 0.4;
    float velo = smoothstep(0.52, 0.80, va) * (0.25 + 0.75 * smoothstep(0.1, 0.5, ah)) * smoothstep(0.0, 0.08, h);
    base = mix(base, base * vec3(1.9, 1.5, 1.4) + vec3(0.04, 0.0, 0.01), velo * 0.22 * fase);

    // 2) humo de tormenta: bultos grandes y blandos en toda la cúpula (ruido 3D de la dirección, no se aplasta hacia el horizonte), con la luz de abajo
    vec2 qb = d.xz / (max(h, 0.0) + 0.60) * 1.25;
    vec2 mov = vec2(-t * 0.016, t * 0.007);
    vec3 p3 = d * vec3(2.1, 2.8, 2.1) + vec3(t * 0.010, t * 0.004, -t * 0.007);
    float w1 = fbm2(p3 * 0.8) - 0.5;
    vec3 wv = vec3(w1, -0.6 * w1, 0.8 * w1);
    vec3 pq = p3 + wv * 1.15;
    float nb = fbm3(pq * 0.9);
    float dt = fbm3(pq * 2.7 + 5.0);
    float cuerpo = nb * 0.70 + dt * 0.30;
    float dens = smoothstep(0.30, 0.70, cuerpo);
    // luz: se compara con el punto un poco más abajo (si ahí hay menos humo, este borde mira a la luz del horizonte)
    float nb2 = Calidad > 0.5 ? fbm3((pq + vec3(0.0, -0.16, 0.0)) * 0.9) : nb - 0.02;
    float lit = clamp(0.45 + (nb - nb2) * 5.5, 0.0, 1.0);
    vec3 sombra = mix(vec3(0.22, 0.03, 0.05), vec3(0.110, 0.004, 0.010), fase);
    vec3 luz = mix(vec3(0.80, 0.14, 0.10), vec3(0.86, 0.100, 0.050), fase);
    vec3 cn = mix(sombra, luz, lit * (0.35 + 0.65 * (1.0 - ah)));
    cn += mix(vec3(0.0), vec3(0.85, 0.30, 0.10), fase) * pow(lit, 3.0) * pow(1.0 - ah, 2.0) * 0.22;   // borde de brasa cerca del horizonte
    cn *= 0.78 + 0.44 * dt;
    float cubre = dens * smoothstep(-0.01, 0.06, h) * (0.65 + 0.35 * fase);
    vec3 col = mix(base, cn, clamp(cubre, 0.0, 0.90));
    vec4 nv = nubesVol(d, fase, 1.0e9);
    col = mix(col, nv.rgb, clamp(nv.a * (0.35 + 0.65 * fase), 0.0, 0.95));

    // 3) bruma del horizonte: la luz de abajo se cuela entre las nubes
    float bruma = exp(-max(h, 0.0) * 6.5);
    float vari = 0.65 + 0.7 * fbm2(d * 2.6 + vec3(t * 0.01, 0.0, 6.0));          // la bruma no es un color liso: hay zonas más claras y más apagadas
    vec3 horN = mix(hor, vec3(0.96, 0.24, 0.10), 0.45 * fase * smoothstep(0.45, 0.85, vari));
    col = mix(col, horN * vec3(1.0, 0.92, 0.9), bruma * 0.24 * vari * (0.55 + 0.45 * fase));

    // 4) polvo de los impactos: naranja marrón, más espeso abajo
    float n2 = Polvo > 0.01 ? fbm2(vec3(qb * 1.9 + mov, 4.2)) : 0.5;
    vec3 pzen = vec3(0.38, 0.045, 0.035);
    vec3 phor = vec3(0.88, 0.17, 0.09);
    vec3 polvo = mix(phor, pzen, smoothstep(0.0, 0.75, ah)) * (0.78 + 0.45 * n2) * (0.85 + 0.3 * lit);
    float pw = Polvo * (1.0 - 0.45 * smoothstep(0.35, 1.0, ah));
    col = mix(col, polvo, clamp(pw, 0.0, 1.0));

    // por debajo del horizonte solo se oscurece; la niebla de Minecraft manda ahí
    col *= 1.0 - 0.30 * smoothstep(0.0, -0.4, h);
    // un empujón más hacia el rojo: el cielo entero se ve ensangrentado, no solo el horizonte
    col *= vec3(1.14, 0.80, 0.78);
    return col;
}


void cuerpo() {
    if (Modo > 14.5) {
        // chispa incandescente: punto blanco-amarillo con borde naranja que se funde (vColor = color y brillo)
        float r = length(vUV * 2.0 - 1.0);
        float g = exp(-r * r * 7.0);
        float c = exp(-r * r * 30.0);
        fragColor = vec4(mix(vColor.rgb, vec3(1.0, 0.95, 0.75), c), clamp(g * vColor.a, 0.0, 1.0));
        return;
    }
    if (Modo > 11.5) {
        vec3 N = normalize(vColor.rgb * 2.0 - 1.0);
        if (Modo < 12.5) {
            // la bola es una esfera exacta calculada por píxel sobre un cartel: el contorno es un círculo perfecto (sin vértices)
            vec3 d0 = normalize(vPos);
            vec3 Cc = HumoA.xyz;
            float rb = HumoA.w;
            float bb = dot(-Cc, d0);
            float hb = bb * bb - (dot(Cc, Cc) - rb * rb);
            if (hb <= 0.0) { discard; }
            float th = -bb - sqrt(hb);
            N = normalize(d0 * th - Cc);
        }
        vec3 V = normalize(-vPos);                  // de este punto hacia la cámara (vPos ya es relativo a la cámara)
        if (dot(N, V) < 0.0 && Modo < 12.5) { N = -N; }   // la bola solo enseña su cara visible
        float nv = clamp(abs(dot(N, V)), 0.0, 1.0);
        float sem = Semilla;
        // ---------------------------------------------- 12: la bola de roca (esfera de verdad, gira despacio)
        if (Modo < 12.5) {
            // bola de lava: esfera lisa, manchas naranjas y rojo oscuro, grietas finas de magma crema, borde rosa-blanco que arde
            float g = Tiempo * 0.10 + sem;
            float cg = cos(g), sg = sin(g);
            vec3 q = vec3(N.x * cg - N.z * sg, N.y, N.x * sg + N.z * cg);
            vec3 w = vec3(fbm2(q * 1.6 + sem), fbm2(q * 1.6 + sem + 11.0), fbm2(q * 1.6 + sem + 23.0));
            vec3 qq = q * 1.9 + (w - 0.5) * 1.5;
            float f = fbm3(qq + sem);
            float m = fbm3(q * 4.0 + sem + 3.0);
            vec3 col = mix(vec3(0.55, 0.09, 0.02), vec3(1.0, 0.56, 0.08), smoothstep(0.25, 0.62, f));
            col = mix(col, vec3(1.0, 0.76, 0.20), smoothstep(0.55, 0.80, f) * 0.7);
            col *= 0.85 + 0.30 * m;
            // grietas: líneas finas donde el ruido cruza un valor (crema brillante con borde naranja)
            float lin = abs(fbm3(qq * 1.15 + sem + 40.0) - 0.5);
            float crack = 1.0 - smoothstep(0.012, 0.05, lin);
            float core = 1.0 - smoothstep(0.0, 0.016, lin);
            col = mix(col, vec3(1.0, 0.72, 0.38), crack * 0.85);
            col = mix(col, vec3(1.0, 0.95, 0.80), core);
            // luz suave: más claro hacia el centro, más oscuro en el limbo antes del borde ardiente
            col *= 0.80 + 0.35 * nv;
            float fr = 1.0 - nv;
            col = mix(col, vec3(1.0, 0.86, 0.80), smoothstep(0.72, 0.97, fr) * 0.8);   // borde rosa-blanco suave
            fragColor = vec4(col, smoothstep(0.0, 0.30, nv));   // el contorno se funde suave (sin escalones de píxeles)
            return;
        }
    }

    // ------------------------------------------------------------------ cielo
    if (Modo < 0.5) {
        fragColor = vec4(cielo(normalize(vPos)), clamp(Fuerza, 0.0, 1.0));
        return;
    }

    // ------------------------------------------------------------------ resplandor: borde fino crema pegado a la bola y un halo naranja corto
    if (Modo < 2.5) {
        // resplandor de la bola incandescente: una luz que se expande (sin anillos), blanca en el centro, naranja y roja hacia fuera
        vec2 p = vUV * 2.0 - 1.0;
        float r = length(p);
        float nucleo = exp(-pow(max(r - 0.136, 0.0) / 0.034, 2.0)) * 0.80 + 0.35 * exp(-pow(max(r - 0.136, 0.0) / 0.07, 2.0));
        float medio = exp(-r * 8.5);
        float lejos = exp(-r * 3.2);
        // remolino de polvo caliente alrededor de la cabeza (como en los videos: anillo suave naranja con vuelta irregular)
        float ang = atan(p.y, p.x);
        float vuelta = 0.65 + 0.55 * sin(ang * 2.0 + r * 9.0 - Tiempo * 1.3 + Semilla) * sin(ang * 3.0 - r * 5.0 + Semilla * 1.7);
        float remo = exp(-pow((r - 0.40) / 0.12, 2.0)) * vuelta + 0.6 * exp(-pow((r - 0.62) / 0.15, 2.0)) * (1.1 - vuelta);
        vec3 col = vec3(1.0, 0.93, 0.70) * nucleo * 0.9 + vec3(1.0, 0.58, 0.14) * medio * 0.85 + vec3(0.90, 0.22, 0.06) * lejos * 0.30 + vec3(0.95, 0.46, 0.17) * remo * 0.12;
        float a = clamp(nucleo * 0.9 + medio * 0.55 + lejos * 0.22 + remo * 0.10, 0.0, 1.0) * smoothstep(0.095, 0.136, r) * vColor.a * (0.94 + 0.06 * sin(Tiempo * 23.0 + Semilla));
        fragColor = vec4(col, a);
        return;
    }

    // ------------------------------------------------------------------ color plano
    if (Modo < 6.5) {
        fragColor = vColor;
        return;
    }

    // ------------------------------------------------------------------ onda expansiva
    if (Modo < 7.5) {
        float v = vUV.y;
        float banda = smoothstep(0.0, 0.7, v) * (1.0 - smoothstep(0.7, 1.0, v));
        float n = fbm3(vec3(vUV.x * 30.0, v * 3.0, Semilla));
        fragColor = vec4(vec3(0.55, 0.22, 0.10) * (0.7 + 0.6 * n), banda * (0.4 + 0.6 * n) * vColor.a);
        return;
    }


    // ------------------------------------------------------------------ humo / polvo suave (sin bordes: neblina que se funde)
    if (Modo > 8.5) {
        if (vUV.x > 5.0) {
            // BOCANADA DE LA ESTELA: vColor.r = edad (0 nace .. 1 se va), g = semilla, a = cuánto; amarillo -> naranja -> humo marrón
            vec2 pe = (vUV - vec2(10.0, 0.0)) * 2.0 - 1.0;
            float e = vColor.r;
            float sm = vColor.g * 40.0;
            float ang = sm * 6.2832;
            vec2 q = mat2(cos(ang), -sin(ang), sin(ang), cos(ang)) * pe;
            float n = fbm2(vec3(q * 1.5 + sm, e * 1.6 + sm));
            float rr = length(pe);
            float forma = 1.0 - smoothstep(0.10 + 0.25 * e, 0.95, rr + 1.0 * (n - 0.5));
            vec3 c = mix(vec3(1.0, 0.80, 0.42), vec3(0.97, 0.50, 0.14), smoothstep(0.0, 0.07, e));
            c = mix(c, vec3(0.66, 0.28, 0.08), smoothstep(0.07, 0.25, e));
            c = mix(c, vec3(0.44, 0.18, 0.07), smoothstep(0.25, 0.55, e));
            c = mix(c, vec3(0.28, 0.11, 0.06), smoothstep(0.55, 1.0, e));
            c *= 0.60 + 0.80 * n;
            c += vec3(1.0, 0.75, 0.35) * (1.0 - smoothstep(0.0, 0.12, e)) * (1.0 - smoothstep(0.0, 0.7, rr)) * 0.30;   // joven: núcleo encendido
            float ram = mix(0.85, 0.78, smoothstep(0.0, 0.12, e));
            ram = mix(ram, 0.59, smoothstep(0.12, 0.35, e));
            ram = mix(ram, 0.34, smoothstep(0.35, 0.65, e));
            ram = mix(ram, 0.0, smoothstep(0.65, 1.0, e));
            float al = forma * ram * (0.55 + 0.9 * n) * vColor.a;
            fragColor = vec4(c, clamp(al, 0.0, 1.0));
            return;
        }
        vec2 p = vUV * 2.0 - 1.0;
        float sem = vColor.g * 40.0;
        float calor = vColor.r;
        float osc = vColor.b;
        // el contorno se deforma con ruido de baja frecuencia para que no parezca un círculo
        vec2 w = Calidad > 0.5 ? vec2(fbm2(vec3(p * 1.3, sem)), fbm2(vec3(p * 1.3 + 7.0, sem))) - 0.5 : vec2(0.0);
        vec2 q = p + w * 0.55;
        float r = length(q);
        float n = fbm3(vec3(q * 1.6, sem * 1.1 + Tiempo * 0.03));
        float n2 = Calidad > 1.5 ? fbm3(vec3(q * 3.2 + 4.0, sem * 1.3)) : n;
        // caída gaussiana: densa en el centro y desvanecida hacia fuera, sin corte
        float dens = exp(-r * r * (2.6 - 0.8 * n)) * (1.0 - smoothstep(0.80, 1.0, r));
        if (dens <= 0.002) { fragColor = vec4(0.0); return; }
        // luz suave desde abajo a la izquierda (el resplandor del horizonte), sin relieve de bola
        float diff = clamp(0.55 - 0.22 * q.x - 0.28 * q.y, 0.0, 1.0);
        vec3 claro = mix(vec3(0.98, 0.50, 0.20), vec3(0.55, 0.24, 0.13), osc);
        vec3 oscuro = mix(vec3(0.60, 0.25, 0.12), vec3(0.22, 0.09, 0.07), osc);
        vec3 col = mix(oscuro, claro, diff * (0.7 + 0.5 * n2));
        vec3 brasa = mix(vec3(0.95, 0.30, 0.06), vec3(1.0, 0.75, 0.38), 1.0 - r);
        col = mix(col, brasa, clamp(calor * (0.25 + 0.7 * (1.0 - r)), 0.0, 1.0) * 0.8);
        float a = dens * (0.45 + 0.55 * n) * (0.8 + 0.4 * n2) * vColor.a;
        fragColor = vec4(col, clamp(a, 0.0, 1.0));
        return;
    }

    // ------------------------------------------------------------------ bola de fuego del impacto (se suma)
    vec2 p = vUV * 2.0 - 1.0;
    float r = length(p);
    float n = fbm3(vec3(p * 2.0, Tiempo * 0.8 + Semilla));
    float a = (1.0 - smoothstep(0.0, 1.0, r + (n - 0.5) * 0.5)) * vColor.a;
    vec3 col = mix(vec3(1.0, 0.45, 0.08), vec3(1.0, 0.95, 0.78), pow(1.0 - r, 2.2));
    fragColor = vec4(col, clamp(a, 0.0, 1.0));
}
// Las nubes del cielo tapan lo que está detrás de ellas: el rastro del meteorito se ve POR DETRÁS de las nubes.
void main() {
    cuerpo();
    if (Modo > 0.5 && Calidad > 0.5) {
        float tf = length(vPos);
        vec4 nb = nubesVol(vPos / max(tf, 1e-4), 0.5, tf);
        float k = 1.0 - clamp(nb.a * 1.15, 0.0, 0.92);
        fragColor.a *= k;
    }
}
