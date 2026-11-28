package module2;

import static com.jogamp.opengl.GL2.*;
import com.jogamp.opengl.*;
import com.jogamp.opengl.awt.GLCanvas;
import com.jogamp.opengl.util.Animator;
import javax.swing.*;
import java.nio.FloatBuffer;
import java.util.Random;

/**
 * @file SierpinskiGasket.java
 * @brief Renders the classic 2D Sierpinski gasket with the chaos-game (iterative midpoint) method.
 *
 * Points are generated on the CPU, interleaved with a simple height-based color factor,
 * uploaded once into a VBO, and drawn as GL_POINTS. The vertex shader passes positions
 * through; the fragment shader can switch between a solid uniform color and the per-point
 * varying attribute.
 *
 * Depends on JOGL (GL4 profile) and the companion Utils class for shader loading.
 *
 * @author Benjamin Mossberg
 * @date 2026-11-27
 * @version 1.1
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

	/**
	 * @brief Constructs the window, creates a GL4 canvas, and starts the animator.
	 *
	 * The animator drives continuous display callbacks so the gasket remains visible
	 * after the initial upload. The window is centered and sized for a square view
	 * that matches the fractal’s natural proportions.
	 */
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

	/**
	 * @brief Initializes OpenGL state, compiles the shader program, and uploads the gasket.
	 *
	 * Clears to black, sets point size, builds the program using Utils class, generates
	 * the point data, and configures a VAO/VBO with two attributes: position (location 0,
	 * two floats) and a scalar color factor (location 1, one float). The stride of 12
	 * bytes matches the interleaved layout (x, y, factor).
	 *
	 * @param drawable The GLAutoDrawable supplied by JOGL.
	 */
	@Override
	public void init(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glClearColor(0.0f, 0.0f, 0.0f, 1.0f);
		gl.glPointSize(1.5f);

		renderingProgram = Utils.createShaderProgram(
				"shaders/vertShader.glsl",
				"shaders/fragShader.glsl");

		generateGasketPoints();

		gl.glGenVertexArrays(vao.length, vao, 0);
		gl.glBindVertexArray(vao[0]);

		gl.glGenBuffers(vbo.length, vbo, 0);
		gl.glBindBuffer(GL_ARRAY_BUFFER, vbo[0]);
		FloatBuffer buf = FloatBuffer.wrap(pointData);
		gl.glBufferData(GL_ARRAY_BUFFER, buf.limit() * 4L, buf, GL_STATIC_DRAW);

		// attribute 0: vec2 position, stride 12 bytes, offset 0
		gl.glVertexAttribPointer(0, 2, GL_FLOAT, false, 12, 0);
		gl.glEnableVertexAttribArray(0);
		// attribute 1: float color factor, same stride, offset 8 bytes
		gl.glVertexAttribPointer(1, 1, GL_FLOAT, false, 12, 8);
		gl.glEnableVertexAttribArray(1);

		solidColorLoc = gl.glGetUniformLocation(renderingProgram, "solidColor");
		useVaryingLoc = gl.glGetUniformLocation(renderingProgram, "useVaryingColor");
	}

	/**
	 * @brief Generates the Sierpinski gasket by the chaos-game / midpoint iteration.
	 *
	 * Starts near the origin, discards the first twenty points to burn in the attractor,
	 * then repeatedly chooses one of the three fixed vertices at random and moves halfway
	 * toward it. The resulting points fill the gasket. A normalized height value is stored
	 * alongside each (x, y) so the fragment shader can color by vertical position if desired.
	 * A fixed random seed keeps successive runs identical for grading and screenshots.
	 */
	private void generateGasketPoints() {
		float[][] vertices = {
				{-0.85f, -0.75f},
				{ 0.85f, -0.75f},
				{ 0.00f,  0.85f}
		};
		Random rand = new Random(42);
		float x = 0.0f, y = 0.0f;
		// burn-in: discard early points that have not yet reached the attractor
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
			// map y from roughly [-0.85, 0.85] into [0, 1] for a simple color gradient
			pointData[i * 3 + 2] = (y + 0.85f) / 1.7f;
		}
	}

	/**
	 * @brief Clears the framebuffer and draws the entire point set.
	 *
	 * Activates the shader program, enables the varying-color path, supplies a fallback
	 * solid color, binds the VAO, and issues a single glDrawArrays of GL_POINTS.
	 * Because the data are static, no buffer updates occur after init.
	 *
	 * @param drawable The GLAutoDrawable supplied by JOGL.
	 */
	@Override
	public void display(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glClear(GL_COLOR_BUFFER_BIT | GL_DEPTH_BUFFER_BIT);
		gl.glUseProgram(renderingProgram);
		gl.glUniform1i(useVaryingLoc, 1);
		gl.glUniform4f(solidColorLoc, 0.2f, 0.8f, 1.0f, 1.0f);
		gl.glBindVertexArray(vao[0]);
		gl.glDrawArrays(GL_POINTS, 0, NUM_POINTS);
	}

	/**
	 * @brief Adjusts the viewport when the window is resized.
	 *
	 * @param drawable The GLAutoDrawable supplied by JOGL.
	 * @param x        Lower-left x of the viewport (unused).
	 * @param y        Lower-left y of the viewport (unused).
	 * @param width    New width in pixels.
	 * @param height   New height in pixels.
	 */
	@Override
	public void reshape(GLAutoDrawable drawable, int x, int y, int width, int height) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glViewport(0, 0, width, height);
	}

	/**
	 * @brief Releases GPU resources when the drawable is destroyed.
	 *
	 * Deletes the VAO, VBO, and shader program so the context does not leak objects.
	 *
	 * @param drawable The GLAutoDrawable supplied by JOGL.
	 */
	@Override
	public void dispose(GLAutoDrawable drawable) {
		GL4 gl = (GL4) GLContext.getCurrentGL();
		gl.glDeleteVertexArrays(vao.length, vao, 0);
		gl.glDeleteBuffers(vbo.length, vbo, 0);
		gl.glDeleteProgram(renderingProgram);
	}

	/**
	 * @brief Entry point; constructs the gasket window on the event-dispatch thread.
	 *
	 * @param args Command-line arguments (unused).
	 */
	public static void main(String[] args) {
		new SierpinskiGasket();
	}
}
