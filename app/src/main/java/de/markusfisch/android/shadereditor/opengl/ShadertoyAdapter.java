package de.markusfisch.android.shadereditor.opengl;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Runs Shadertoy "Image" code as is, by adding what the site adds. */
final class ShadertoyAdapter {
	private static final Pattern SKIP = Pattern.compile(
			"/\\*.*?\\*/|//[^\n]*|(?m:^[ \t]*#(?:[^\n]*\\\\\n)*[^\n]*)", Pattern.DOTALL);
	private static final Pattern TYPE = Pattern.compile(
			"\\b(float|int|uint|bool|[biu]?vec[234]|mat[234](?:x[234])?)\\s+(?=[A-Za-z_])");
	static final String HEADER = "#version 300 es\n" +
			"#define SHADER_EDITOR 1\n" +
			"precision highp float;\n" +
			"precision highp int;\n" +
			"uniform vec2 resolution;\n" +
			"uniform float time;\n" +
			"uniform int frame;\n" +
			"uniform vec4 mouse;\n" +
			"uniform vec4 date;\n" +
			"uniform highp sampler2D iChannel0, iChannel1, iChannel2, iChannel3;\n" +
			"#define iResolution vec3(resolution, 1.0)\n" +
			"#define iTime time\n" +
			"#define iFrame frame\n" +
			"#define iMouse mouse\n" +
			"#define iDate date\n" +
			"#define iTimeDelta (1.0 / 60.0)\n" +
			"#define iFrameRate 60.0\n" +
			"out vec4 st_color;\n";
	private static final String FOOTER = "\nvoid main() {\n" +
			"st_color = vec4(0);\n" +
			"mainImage(st_color, gl_FragCoord.xy);\n" +
			"st_color.a = 1.0;\n}\n";

	static boolean matches(String source) {
		String code = mask(source);
		return code.matches("(?s).*\\bvoid\\s+mainImage\\s*\\(.*") &&
				!code.matches("(?s).*\\bvoid\\s+main\\s*\\(.*");
	}

	static String adapt(String source) {
		// the user's own names must not collide with the app's uniforms
		String user = source.replaceAll("\\b(resolution|time|frame|mouse|date)\\b", "st_$1");
		return HEADER + zeroInit(user) + FOOTER;
	}

	/** Blanks comments, directives and structs, keeping every position. */
	private static String mask(String source) {
		char[] out = source.toCharArray();
		for (Pattern p : new Pattern[]{SKIP, Pattern.compile("\\bstruct\\b[^{]*\\{[^}]*\\}")}) {
			Matcher m = p.matcher(new String(out));
			while (m.find()) {
				for (int i = m.start(); i < m.end(); ++i) {
					if (out[i] != '\n') {
						out[i] = ' ';
					}
				}
			}
		}
		return new String(out);
	}

	/** WebGL zeroes local variables; phone GPUs don't, so do it here. */
	private static String zeroInit(String source) {
		String code = mask(source);
		StringBuilder out = new StringBuilder(source);
		List<int[]> spots = new ArrayList<>();
		List<String> types = new ArrayList<>();
		Matcher m = TYPE.matcher(code);
		while (m.find()) {
			if (!startsStatement(code, m.start())) {
				continue;
			}
			int depth = 0;
			int begin = m.end();
			for (int i = begin; i < code.length(); ++i) {
				char c = code.charAt(i);
				if (c == '(' || c == '[') {
					++depth;
				} else if (c == ')' || c == ']') {
					--depth;
				}
				if (depth < 0 || c == '{') {
					break;
				}
				if (depth == 0 && (c == ',' || c == ';')) {
					String part = code.substring(begin, i);
					if (part.matches("\\s*[A-Za-z_]\\w*\\s*")) {
						int end = i;
						while (Character.isWhitespace(code.charAt(end - 1))) {
							--end;
						}
						spots.add(new int[]{end});
						types.add(m.group(1));
					} else if (!part.contains("=") && !part.contains("[")) {
						break; // prototype or something else
					}
					begin = i + 1;
					if (c == ';') {
						break;
					}
				}
			}
		}
		for (int i = spots.size() - 1; i >= 0; --i) {
			out.insert(spots.get(i)[0], "=" + types.get(i) + "(0)");
		}
		return out.toString();
	}

	private static boolean startsStatement(String code, int at) {
		int i = at - 1;
		while (i >= 0 && Character.isWhitespace(code.charAt(i))) {
			--i;
		}
		if (i < 0 || "{};)".indexOf(code.charAt(i)) >= 0) {
			return true;
		}
		return code.charAt(i) == '(' && code.substring(0, i).trim().endsWith("for");
	}
}
