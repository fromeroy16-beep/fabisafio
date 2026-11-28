package fabisafio.cliente.cine;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.GZIPInputStream;

/**
 * Una cinemática grabada del visor (cine/&lt;id&gt;.bin): la escena 3D cuadro a cuadro (objetos, luces, cámara), las
 * texturas, las geometrías y las capas 2D en parches. Se lee entera fuera del hilo de dibujo; las texturas y los buffers
 * de la GPU se arman después, al dibujar.
 */
public final class DatosCine {
	public static final int MASCARA_TODO = 1;

	public record Tex(int wrapS, int wrapT, boolean cerca, boolean srgb, boolean voltear, byte[] png) {
	}

	public record Geo(int nv, float[] pos, float[] nor, float[] uv, float[] col, int[] idx, int desde, int cuantos) {
	}

	public record Inst(int n, float[] m, float[] col) {
	}

	public record Mat(int tipo, float r, float g, float b, float op, boolean transp, float alphaTest, int lado, boolean escribeProf,
		boolean pruebaProf, int mezcla, int mapa, float[] uv, float er, float eg, float eb, int mapaEmis, float[] euv, boolean colVert,
		float[] corte, boolean escribeColor) {
	}

	public record Img(int x, int y, int w, int h, byte[] png) {
	}

	public record Luz(int tipo, int id, float[] c, float[] p, float[] d, float dist, float decae, float cono, float pen, float[] suelo) {
	}

	public record Obj(int id, int tipo, int geo, int mat, int inst, float[] m) {
	}

	public record Render(float[] vista, float[] proy, Luz[] luces, Obj[] objs) {
	}

	/** Destello redondo: capa, x, y, radio, alfa, color rgb, aditivo, alfa global. */
	public record Destello(int capa, float x, float y, float r, float a, int rgb, boolean aditivo, float alfaGlobal) {
	}

	public record Cuadro(float escala, float capaOp, float lienzoOp, boolean juego, float fondo, int[] ops, int[][] parches, int[][] tintes,
		Destello[] destellos, Render render) {
	}

	public float fps;
	public int n;
	public float fin;
	public int flags;
	public byte[][] degradados;
	public Tex[] tex;
	public Geo[] geo;
	public Inst[] inst;
	public Mat[] mat;
	public Img[] img;
	public Cuadro[] cuadros;

	public static DatosCine leer(InputStream entrada) throws IOException {
		DataInputStream in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(entrada, 1 << 16), 1 << 16));
		byte[] magia = new byte[4];
		in.readFully(magia);
		if (magia[0] != 'F' || magia[1] != 'C' || magia[2] != 'I' || magia[3] != 'N') {
			throw new IOException("no es una cinemática");
		}
		int ver = in.readInt();
		if (ver != 1) {
			throw new IOException("versión " + ver);
		}
		DatosCine d = new DatosCine();
		d.fps = in.readFloat();
		d.n = in.readInt();
		d.fin = in.readFloat();
		d.flags = in.readInt();
		d.degradados = new byte[in.readInt()][];
		for (int i = 0; i < d.degradados.length; i++) {
			d.degradados[i] = bytes(in);
		}
		d.tex = new Tex[in.readInt()];
		for (int i = 0; i < d.tex.length; i++) {
			int ws = in.readByte(), wt = in.readByte();
			boolean cerca = in.readByte() != 0, srgb = in.readByte() != 0, voltear = in.readByte() != 0;
			d.tex[i] = new Tex(ws, wt, cerca, srgb, voltear, bytes(in));
		}
		d.geo = new Geo[in.readInt()];
		for (int i = 0; i < d.geo.length; i++) {
			int nv = in.readInt();
			int fl = in.readByte();
			float[] pos = floats(in, nv * 3);
			float[] nor = (fl & 1) != 0 ? floats(in, nv * 3) : null;
			float[] uv = (fl & 2) != 0 ? floats(in, nv * 2) : null;
			float[] col = (fl & 4) != 0 ? floats(in, nv * 3) : null;
			int[] idx = ints(in, in.readInt());
			d.geo[i] = new Geo(nv, pos, nor, uv, col, idx, in.readInt(), in.readInt());
		}
		d.inst = new Inst[in.readInt()];
		for (int i = 0; i < d.inst.length; i++) {
			int k = in.readInt();
			float[] m = floats(in, k * 16);
			float[] col = in.readByte() != 0 ? floats(in, k * 3) : null;
			d.inst[i] = new Inst(k, m, col);
		}
		d.mat = new Mat[in.readInt()];
		for (int i = 0; i < d.mat.length; i++) {
			int tipo = in.readByte();
			float r = in.readFloat(), g = in.readFloat(), b = in.readFloat(), op = in.readFloat();
			boolean tr = in.readByte() != 0;
			float at = in.readFloat();
			int lado = in.readByte();
			boolean dw = in.readByte() != 0, dt = in.readByte() != 0;
			int bl = in.readByte();
			int mapa = in.readInt();
			float[] uv = floats(in, 6);
			float er = in.readFloat(), eg = in.readFloat(), eb = in.readFloat();
			int emap = in.readInt();
			float[] euv = floats(in, 6);
			boolean vc = in.readByte() != 0;
			float[] corte = in.readByte() != 0 ? floats(in, 4) : null;
			boolean cw = in.readByte() != 0;
			d.mat[i] = new Mat(tipo, r, g, b, op, tr, at, lado, dw, dt, bl, mapa, uv, er, eg, eb, emap, euv, vc, corte, cw);
		}
		d.img = new Img[in.readInt()];
		for (int i = 0; i < d.img.length; i++) {
			int x = in.readShort(), y = in.readShort(), w = in.readShort(), h = in.readShort();
			d.img[i] = new Img(x, y, w, h, bytes(in));
		}
		d.cuadros = new Cuadro[d.n];
		for (int i = 0; i < d.n; i++) {
			float esc = in.readFloat(), capaOp = in.readFloat(), lienzoOp = in.readFloat();
			boolean juego = in.readByte() != 0;
			float fondo = in.readFloat();
			int[] ops = new int[3];
			int[][] parches = new int[3][];
			int[][] tintes = new int[3][];
			for (int k = 0; k < 3; k++) {
				ops[k] = in.readByte();
				parches[k] = ints(in, in.readShort());
				tintes[k] = ints(in, in.readByte());
			}
			Destello[] ds = new Destello[in.readShort()];
			for (int k = 0; k < ds.length; k++) {
				int capa = in.readByte();
				float x = in.readFloat(), y = in.readFloat(), r = in.readFloat(), a = in.readFloat();
				int rgb = in.readInt();
				boolean mas = in.readByte() != 0;
				ds[k] = new Destello(capa, x, y, r, a, rgb, mas, in.readFloat());
			}
			Render rd = null;
			if (in.readByte() != 0) {
				float[] vista = floats(in, 16), proy = floats(in, 16);
				Luz[] luces = new Luz[in.readShort()];
				for (int k = 0; k < luces.length; k++) {
					int t = in.readByte(), id = in.readInt();
					float[] c = floats(in, 3), p = floats(in, 3), dir = floats(in, 3);
					float dist = in.readFloat(), decae = in.readFloat(), cono = in.readFloat(), pen = in.readFloat();
					luces[k] = new Luz(t, id, c, p, dir, dist, decae, cono, pen, floats(in, 3));
				}
				Obj[] objs = new Obj[in.readShort()];
				for (int k = 0; k < objs.length; k++) {
					int id = in.readInt(), tipo = in.readByte(), geo = in.readInt(), mat = in.readInt(), inst = in.readInt();
					objs[k] = new Obj(id, tipo, geo, mat, inst, floats(in, 12));
				}
				rd = new Render(vista, proy, luces, objs);
			}
			d.cuadros[i] = new Cuadro(esc, capaOp, lienzoOp, juego, fondo, ops, parches, tintes, ds, rd);
		}
		return d;
	}

	private static byte[] bytes(DataInputStream in) throws IOException {
		byte[] b = new byte[in.readInt()];
		in.readFully(b);
		return b;
	}

	private static float[] floats(DataInputStream in, int n) throws IOException {
		float[] f = new float[n];
		for (int i = 0; i < n; i++) {
			f[i] = in.readFloat();
		}
		return f;
	}

	private static int[] ints(DataInputStream in, int n) throws IOException {
		int[] v = new int[n];
		for (int i = 0; i < n; i++) {
			v[i] = in.readInt();
		}
		return v;
	}
}
