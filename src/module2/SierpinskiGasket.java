package module2;

import static com.jogamp.opengl.GL.*;
import static com.jogamp.opengl.GL2.*;
import com.jogamp.opengl.*;
import com.jogamp.opengl.awt.GLCanvas;
import com.jogamp.opengl.util.Animator;
import javax.swing.*;
import java.nio.FloatBuffer;
import java.util.Random;

/**
 * Module 2 Critical Thinking: Sierpinski Gasket
 * Renders the classic 2D Sierpinski gasket using the iterative (chaos game / midpoint) method.
 * Points are generated in Java, loaded into a VBO, and drawn as GL_POINTS.
 * Vertex shader passes positions through; fragment shader supports solid or varying color by attribute.
 *
 */
public class SierpinskiGasket extends JFrame implements GLEventListener {
	
	private static final int NUM_POINTS = 150000;  // high count for dense, even appearance
	private static final int WINDOW_WIDTH = 800;
	private static final int WINDOW_HEIGHT = 800;
	
	private GLCanvas canvas;
	private int renderingProgram;
	private int[] vao = new int[1];
	private int[] vbo = new int[1];
	private float[] pointData;  // interleaved: x, y, colorFactor
	private int solidColorLoc, useVaryingLoc;
	
	public SierpinskiGasket() {
		setTitle("CSC405 Module 2 CT - Sierpinski Gasket");
		setSize(WINDOW_WIDTH, WINDOW_HEIGHT);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setLocationRelativeTo(null);
		
		GLProfile profile = GLProfile.get(GLProfile.GL4);
		GLCapabilities capabilities = new GLCapabilities(profile);
		canvas = new GLCanvas(capabilities);
		canvas.addGLEventListener(this);
		getContentPane().add(canvas);
		
		Animator animator = new Animator(canvas);
		animator.start();
		
		setVisible(true);
	}
	@Override
	public void init(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
		gl.glPointSize(1.5f);
		
		renderingProgram = createShaderProgram(gl);
		generateGasketPoints();
		
		gl.glGenVertexArrays(vao.length, vao, 0);
		gl.glBindVertexArray(vao[0]);
		
		gl.glGenBuffers(vbo.length, vbo, 0);
		gl.glBindBuffer(GL_ARRAY_BUFFER, vbo[0]);
		FloatBuffer buf = FloatBuffer.wrap(pointData);
		gl.glBufferData(GL_ARRAY_BUFFER, buf.limit() * 4L, buf, GL_STATIC_DRAW);
		
		// position (location 0): 2 floats
		gl.glVertexAttribPointer(0, 2, GL_FLOAT, false, 12, 0);  // stride 3*4=12
		gl.glEnableVertexAttribArray(0);
		
		// color factor (location 1): 1 float
		gl.glVertexAttribPointer(1, 1, GL_FLOAT, false, 12, 8);  // offset 2*4=8
		gl.glEnableVertexAttribArray(1);
		
		solidColorLoc = gl.glGetUniformLocation(renderingProgram, "solidColor");
		useVaryingLoc = gl.glGetUniformLocation(renderingProgram, "useVaryingColor");
	}
	
	private void generateGasketPoints() {
		// Classic three vertices of an equilateral triangle
		float[][] vertices = {
				{-0.85f, -0.75f},
				{ 0.85f, -0.75f},
				{ 0.00f,  0.85f}
		};
		
		Random rand = new Random(42);  // fixed seed for Douglas Adams
		float x = 0.0f;
		float y = 0.0f;
		
		// Discard first few points to ensure we are inside the attractor
		for (int i = 0; i < 20; i++) {
			int idx = rand.nextInt(3);
			x = (x + vertices[idx][0]) / 2.0f;
			y = (y + vertices[idx][1]) / 2.0f;
		}
		
		pointData = new float[NUM_POINTS * 3];
		for (int i = 0; i < NUM_POINTS; i++) {
			int idx = rand.nextInt(3);
			x = (x + vertices[idx][0]) / 2.0f;
			y = (y + vertices[idx][1]) / 2.0f;
			
			pointData[i * 3]     = x;
			pointData[i * 3 + 1] = y;
			// color factor: normalized "depth" proxy using y-position (higher = cooler)
			pointData[i * 3 + 2] = (y + 0.85f) / 1.7f;
		}
	}
	
	@Override
	public void display(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
		gl.glUseProgram(renderingProgram);
		
		// Toggle this to demonstrate solid vs varying color (meets reflection requirement)
		gl.glUniform1i(useVaryingLoc, 1);  // 1 = vary by attribute; 0 = solid
		gl.glUniform4f(solidColorLoc, 0.2f, 0.8f, 1.0f, 1.0f);  // cyan if solid
		
		gl.glBindVertexArray(vao[0]);
		gl.glDrawArrays(GL_POINTS, 0, NUM_POINTS);
	}
	
	@Override
	public void reshape(GLAutoDrawable drawable, int x, int y, int width, int height) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glViewport(0, 0, width, height);
	}
	
	@Override
	public void dispose(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glDeleteVertexArrays(vao.length, vao, 0);
		gl.glDeleteBuffers(vbo.length, vbo, 0);
		gl.glDeleteProgram(renderingProgram);
	}
	
	private int createShaderProgram(GL4 gl) {
		// In a full submission, load from external files via Utils.readShaderSource as in Gordon & Clevenger §2.3.
		// For this draft, shaders are expected to be compiled from the accompanying .glsl files.
		// Minimal inline fallback shown for completeness; replace with file loading in final.
		String[] vshaderSource = readShaderSource("shaders/vertShader.glsl");
		String[] fshaderSource = readShaderSource("shaders/fragShader.glsl");
		
		int vShader = gl.glCreateShader(GL_VERTEX_SHADER);
		gl.glShaderSource(vShader, vshaderSource.length, vshaderSource, null, 0);
		gl.glCompileShader(vShader);
		
		int fShader = gl.glCreateShader(GL_FRAGMENT_SHADER);
		gl.glShaderSource(fShader, fshaderSource.length, fshaderSource, null, 0);
		gl.glCompileShader(fShader);
		
		int vfprogram = gl.glCreateProgram();
		gl.glAttachShader(vfprogram, vShader);
		gl.glAttachShader(vfprogram, fShader);
		gl.glLinkProgram(vfprogram);
		
		// Error checking (as emphasized in §2.2)
		int[] status = new int[1];
		gl.glGetShaderiv(vShader, GL_COMPILE_STATUS, status, 0);
		if (status[0] == GL_FALSE) System.err.println("Vertex shader compile error");
		gl.glGetShaderiv(fShader, GL_COMPILE_STATUS, status, 0);
		if (status[0] == GL_FALSE) System.err.println("Fragment shader compile error");
		gl.glGetProgramiv(vfprogram, GL_LINK_STATUS, status, 0);
		if (status[0] == GL_FALSE) System.err.println("Program link error");
		
		return vfprogram;
	}
	
	private String[] readShaderSource(String filename) {
		java.util.ArrayList<String> lines = new java.util.ArrayList<>();
		try (java.util.Scanner sc = new java.util.Scanner(new java.io.File(filename))) {
			while (sc.hasNextLine()) {
				lines.add(sc.nextLine() + "\n");
			}
		} catch (java.io.IOException e) {
			System.err.println("Cannot open shader file: " + filename);
			e.printStackTrace();
		}
		return lines.toArray(new String[0]);
	}
	
	public static void main(String[] args) {
		new SierpinskiGasket();
	}
}
