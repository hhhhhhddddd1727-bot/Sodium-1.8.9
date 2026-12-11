#version 120
uniform sampler2D Backdrop;
uniform sampler2D Frosted;
uniform vec4 Bounds;
uniform vec4 Screen;
uniform vec2 ViewportOrigin;
uniform float Radius;
uniform vec4 Tint;
uniform vec2 Pointer;
uniform float Hover;
uniform float Blur;

float distanceToLens(vec2 point) {
    vec2 q = abs(point) - Bounds.zw * 0.5 + Radius;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - Radius;
}

vec3 softBackdrop(vec2 uv, vec2 stepSize) {
    vec3 c = texture2D(Backdrop, uv).rgb * 0.28;
    c += texture2D(Backdrop, uv + vec2(stepSize.x, 0.0)).rgb * 0.12;
    c += texture2D(Backdrop, uv - vec2(stepSize.x, 0.0)).rgb * 0.12;
    c += texture2D(Backdrop, uv + vec2(0.0, stepSize.y)).rgb * 0.12;
    c += texture2D(Backdrop, uv - vec2(0.0, stepSize.y)).rgb * 0.12;
    c += texture2D(Backdrop, uv + stepSize).rgb * 0.055;
    c += texture2D(Backdrop, uv - stepSize).rgb * 0.055;
    c += texture2D(Backdrop, uv + vec2(stepSize.x, -stepSize.y)).rgb * 0.055;
    c += texture2D(Backdrop, uv + vec2(-stepSize.x, stepSize.y)).rgb * 0.055;
    return c;
}

void main() {
    vec2 uv = (gl_FragCoord.xy - ViewportOrigin) / Screen.zw;
    vec2 position = vec2(uv.x, 1.0 - uv.y) * Screen.xy;
    vec2 p = position - Bounds.xy - Bounds.zw * 0.5;
    float d = distanceToLens(p);
    float pixel = Screen.x / Screen.z;
    float coverage = 1.0 - smoothstep(-pixel * 0.65, pixel * 0.65, d);
    if (coverage < 0.001) discard;

    // Surface normal from the rounded-rectangle distance field; strongest at the bevel.
    vec2 n = normalize(vec2(distanceToLens(p + vec2(0.3, 0.0)) - distanceToLens(p - vec2(0.3, 0.0)),
                            distanceToLens(p + vec2(0.0, 0.3)) - distanceToLens(p - vec2(0.0, 0.3))) + vec2(0.00001));
    float bevel = max(2.0, min(9.0, Radius * 0.7));
    float edge = 1.0 - smoothstep(0.0, bevel, -d);
    float refraction = sin(edge * 1.570796) * (2.5 + Hover * 1.0);
    vec2 offset = vec2(-n.x, n.y) * refraction / Screen.xy;
    // Gentle magnification through the body, stronger bending around the rim.
    vec2 magnify = vec2(-p.x, p.y) * 0.008 / Screen.xy;
    vec2 refracted = clamp(uv + offset + magnify, vec2(0.001), vec2(0.999));
    vec3 scene = softBackdrop(refracted, vec2(Blur) / Screen.xy);
    if (Blur > 1.0) scene = mix(texture2D(Frosted, refracted).rgb, scene, edge * 0.65);
    float luminance = dot(scene, vec3(0.2126, 0.7152, 0.0722));
    float veil = Tint.a + (1.0 - luminance) * 0.12;
    vec3 body = mix(scene, Tint.rgb, min(0.87, veil));

    vec2 toPointer = normalize(Pointer - position + vec2(0.001));
    float fixedLight = dot(n, normalize(vec2(-0.65, -0.76)));
    float movingLight = dot(n, toPointer);
    float rim = exp(-abs(d + pixel * 0.65) / (pixel * 0.8));
    float specular = pow(max(0.0, fixedLight), 5.0) * 0.55;
    specular += pow(max(0.0, movingLight), 9.0) * (0.10 + Hover * 0.22);
    specular += pow(max(0.0, -fixedLight), 7.0) * 0.13;
    body += vec3(specular * rim + edge * edge * 0.035);
    body -= vec3(pow(max(0.0, -fixedLight), 2.0) * rim * 0.10);
    gl_FragColor = vec4(body, coverage);
}
