precision mediump float;
uniform vec4 u_Color; // We will pass a solid color to this shader

void main() {
    gl_FragColor = u_Color;
}