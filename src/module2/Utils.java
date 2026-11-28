package module2;

import static com.jogamp.opengl.GL2.*;
import com.jogamp.opengl.*;
import java.io.File;
import java.io.IOException;
import java.util.Scanner;
import java.util.Vector;

/**
 * @file Utils.java
 * @brief Minimal shader-loading and program-creation helpers.
 *
 * Reads GLSL source from ordinary text files, compiles a vertex and fragment shader,
 * links them into a program, and reports compile or link failures to standard error.
 * 
 * @author Benjamin Mossberg
 * @date 2026-11-25
 * @version 1.0
 */
public class Utils {

	/**
	 * @brief Reads an entire shader source file into an array of lines.
	 *
	 * Each line is terminated with a newline so the OpenGL driver receives the same
	 * text the author wrote. On any I/O failure the method prints a diagnostic and
	 * returns null so the caller can abort program creation.
	 *
	 * @param filename Path to the .glsl file, relative to the working directory.
	 * @return Array of source lines, or null if the file cannot be read.
	 */
	public static String[] readShaderSource(String filename) {
		Vector<String> lines = new Vector<>();
		try (Scanner sc = new Scanner(new File(filename))) {
			while (sc.hasNextLine()) {
				lines.add(sc.nextLine() + "\n");
			}
		} catch (IOException e) {
			System.err.println("IOException reading shader file: " + filename);
			e.printStackTrace();
			return null;
		}
		return lines.toArray(new String[0]);
	}

	/**
	 * @brief Compiles a vertex/fragment pair and links them into a program object.
	 *
	 * Loads both sources, creates and compiles the two shaders, attaches them to a
	 * new program, and links. Compile and link status are checked immediately;
	 * any failure is written to standard error. The method returns the program id
	 * (or 0 if a source file could not be read).
	 *
	 * @param vertFile Path to the vertex-shader source.
	 * @param fragFile Path to the fragment-shader source.
	 * @return OpenGL program object name, or 0 on early failure.
	 */
	public static int createShaderProgram(String vertFile, String fragFile) {
		GL4 gl = (GL4) GLContext.getCurrentGL();

		String[] vshaderSource = readShaderSource(vertFile);
		String[] fshaderSource = readShaderSource(fragFile);
		if (vshaderSource == null || fshaderSource == null) return 0;

		int vShader = gl.glCreateShader(GL_VERTEX_SHADER);
		gl.glShaderSource(vShader, vshaderSource.length, vshaderSource, null, 0);
		gl.glCompileShader(vShader);
		checkCompileStatus(gl, vShader, "vertex");

		int fShader = gl.glCreateShader(GL_FRAGMENT_SHADER);
		gl.glShaderSource(fShader, fshaderSource.length, fshaderSource, null, 0);
		gl.glCompileShader(fShader);
		checkCompileStatus(gl, fShader, "fragment");

		int program = gl.glCreateProgram();
		gl.glAttachShader(program, vShader);
		gl.glAttachShader(program, fShader);
		gl.glLinkProgram(program);
		checkLinkStatus(gl, program);

		return program;
	}

	/**
	 * @brief Reports a shader compile failure if the status flag is false.
	 *
	 * @param gl     Current GL4 context.
	 * @param shader Shader object to inspect.
	 * @param type   Human-readable label (“vertex” or “fragment”) for the message.
	 */
	private static void checkCompileStatus(GL4 gl, int shader, String type) {
		int[] status = new int[1];
		gl.glGetShaderiv(shader, GL_COMPILE_STATUS, status, 0);
		if (status[0] == GL_FALSE) {
			System.err.println(type + " shader compile error:");
			printShaderLog(gl, shader);
		}
	}

	/**
	 * @brief Reports a program link failure if the status flag is false.
	 *
	 * @param gl      Current GL4 context.
	 * @param program Program object to inspect.
	 */
	private static void checkLinkStatus(GL4 gl, int program) {
		int[] status = new int[1];
		gl.glGetProgramiv(program, GL_LINK_STATUS, status, 0);
		if (status[0] == GL_FALSE) {
			System.err.println("Program link error:");
			printProgramLog(gl, program);
		}
	}

	/**
	 * @brief Prints the info log of a shader object when the log length is non-zero.
	 *
	 * @param gl     Current GL4 context.
	 * @param shader Shader whose log should be retrieved.
	 */
	private static void printShaderLog(GL4 gl, int shader) {
		int[] len = new int[1];
		gl.glGetShaderiv(shader, GL_INFO_LOG_LENGTH, len, 0);
		if (len[0] > 0) {
			byte[] log = new byte[len[0]];
			gl.glGetShaderInfoLog(shader, len[0], null, 0, log, 0);
			System.err.println(new String(log));
		}
	}

	/**
	 * @brief Prints the info log of a program object when the log length is non-zero.
	 *
	 * @param gl      Current GL4 context.
	 * @param program Program whose log should be retrieved.
	 */
	private static void printProgramLog(GL4 gl, int program) {
		int[] len = new int[1];
		gl.glGetProgramiv(program, GL_INFO_LOG_LENGTH, len, 0);
		if (len[0] > 0) {
			byte[] log = new byte[len[0]];
			gl.glGetProgramInfoLog(program, len[0], null, 0, log, 0);
			System.err.println(new String(log));
		}
	}
}
