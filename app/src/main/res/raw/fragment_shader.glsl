// Sets the precision for floating point numbers
precision mediump float;

// This receives the color value interpolated from the vertex shader
varying vec4 v_Color;

void main() {
  // gl_FragColor is a special required output that sets the final pixel color
  gl_FragColor = v_Color;
}