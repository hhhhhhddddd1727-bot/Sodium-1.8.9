#version 120
uniform sampler2D Backdrop;
uniform vec2 Direction;
varying vec2 texCoord;
void main() {
    vec3 c = texture2D(Backdrop, texCoord).rgb * 0.227027;
    c += (texture2D(Backdrop, texCoord + Direction).rgb + texture2D(Backdrop, texCoord - Direction).rgb) * 0.1945946;
    c += (texture2D(Backdrop, texCoord + Direction * 2.0).rgb + texture2D(Backdrop, texCoord - Direction * 2.0).rgb) * 0.1216216;
    c += (texture2D(Backdrop, texCoord + Direction * 3.0).rgb + texture2D(Backdrop, texCoord - Direction * 3.0).rgb) * 0.054054;
    c += (texture2D(Backdrop, texCoord + Direction * 4.0).rgb + texture2D(Backdrop, texCoord - Direction * 4.0).rgb) * 0.016216;
    gl_FragColor = vec4(c, 1.0);
}
