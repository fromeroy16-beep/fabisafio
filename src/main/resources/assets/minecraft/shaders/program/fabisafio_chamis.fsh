#version 150
// Código generado por Claude (Anthropic).
// Momento Chamis (del Momento Nutria del mod prototipo "Ruleta", CC BY-NC-SA 4.0): el mundo se deforma como en el video.
//  - Arcoíris: TODA la imagen cambia de tono muy rápido (el cielo pasa por amarillo, rosa, celeste, verde... y el pasto
//    al color opuesto). Medido en el video: ~6 vueltas de color por segundo (unos 36° de tono por cuadro a 60 fps),
//    siempre hacia delante, y la imagen un poco más saturada. Se gira el tono sin cambiar el brillo (espacio YIQ).
//  - Líneas: cada fila de la pantalla se corre a un lado en zigzag (dientes de sierra de ~1/68 del alto de la pantalla),
//    por eso los bordes verticales se ven dentados como en el video.
//  - Además: ondas suaves y desenfoque con colores separados en cada golpe de la música.
//  - Fabisafío: toda la distorsión va SOLO hacia los lados (sin ondas verticales, sin zoom ni giro, desenfoque horizontal),
//    para que la pantalla no parezca temblar ni moverse en todas direcciones.
// Golpe (0..1) sube en cada golpe; Fuerza (0..1) es la entrada y salida; Arco (0..1) enciende el arcoíris y las líneas.

uniform sampler2D DiffuseSampler;
uniform vec2 InSize;
uniform float Tiempo;
uniform float Fuerza;
uniform float Golpe;
uniform float Arco;

in vec2 texCoord;
out vec4 fragColor;

// Ajustes sacados del video
const float VUELTAS_POR_SEGUNDO = 6.1;   // velocidad del cambio de color
const float SATURACION = 1.25;           // el cielo del video sale ~25% más saturado
const float FILAS = 68.0;                // dientes del zigzag a lo alto de la pantalla
const float ZIGZAG = 0.0042;             // cuánto se corre cada fila (fracción del ancho)

vec3 muestra(vec2 uv) {
    return texture(DiffuseSampler, clamp(uv, 0.001, 0.999)).rgb;
}

vec3 girarTono(vec3 c, float ang) {
    // RGB -> YIQ, se gira el color (I,Q) y se vuelve: el brillo (Y) no cambia
    float y = dot(c, vec3(0.299, 0.587, 0.114));
    float i = dot(c, vec3(0.596, -0.274, -0.322));
    float q = dot(c, vec3(0.211, -0.523, 0.312));
    float cs = cos(ang), sn = sin(ang);
    vec2 iq = vec2(i * cs - q * sn, i * sn + q * cs) * SATURACION;
    return vec3(y + 0.956 * iq.x + 0.621 * iq.y,
                y - 0.272 * iq.x - 0.647 * iq.y,
                y - 1.106 * iq.x + 1.703 * iq.y);
}

void main() {
    float t = Tiempo;
    vec2 uv = texCoord;
    // líneas en zigzag: cada fila se corre a un lado, en dientes de sierra que bajan despacio
    float fila = uv.y * FILAS + t * 1.5;
    float diente = abs(fract(fila) - 0.5) * 2.0 - 0.5;       // -0.5..0.5, en triángulo
    uv.x += diente * ZIGZAG * 2.0 * Arco;
    // ondas solo hacia los lados (más fuertes hacia los bordes de arriba y abajo)
    float borde = abs(uv.y - 0.5);
    float onda = sin(uv.y * 9.0 + t * 3.3) + 0.5 * sin(uv.y * 23.0 - t * 5.1);
    uv.x += onda * (0.003 + 0.007 * borde + 0.010 * Golpe) * Fuerza;
    // desenfoque horizontal + colores separados hacia los lados (sobre todo en los golpes)
    vec3 suma = vec3(0.0);
    float largo = (0.004 + 0.02 * Golpe) * Fuerza;
    float sep = (0.002 + 0.008 * Golpe) * Fuerza;
    for (float k = 0.0; k < 8.0; k += 1.0) {
        vec2 p = uv + vec2(largo * (k / 7.0 - 0.5), 0.0);
        suma += vec3(muestra(p + vec2(sep, 0.0)).r, muestra(p).g, muestra(p - vec2(sep, 0.0)).b);
    }
    vec3 col = suma / 8.0;

    // el arcoíris del video: giro de tono de toda la imagen
    vec3 girado = girarTono(col, t * VUELTAS_POR_SEGUNDO * 6.2831853);
    col = mix(col, girado, Arco);
    col += col * 0.25 * Golpe * Fuerza;
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
