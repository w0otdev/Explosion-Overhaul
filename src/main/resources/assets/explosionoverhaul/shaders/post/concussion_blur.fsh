#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform BlurParams {
    vec2 InSize;
    vec2 OutSize;
    float Intensity;
    float Vignette;
    float Heartbeat;
    float Desaturation;
};

layout(location = 0) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

const int SAMPLES = 16;
const float CA_strength = 0.02;

void main() {
    float masterAlpha = smoothstep(0.0, 0.25, Intensity);

    if (masterAlpha <= 0.0) {
        fragColor = texture(InSampler, texCoord);
        return;
    }

    vec2 uv = texCoord;
    vec2 center = vec2(0.5, 0.5);
    vec2 toCenter = uv - center;
    float dist = length(toCenter);

    float distortionStrength = (Intensity * 0.4) + (Heartbeat * 0.1);

    vec3 color = vec3(0.0);
    float totalWeight = 0.0;

    float blurBase = (Intensity * 0.05) + (Heartbeat * 0.05);

    for (int i = 0; i < SAMPLES; i++) {
        float scale = 1.0 - blurBase * (float(i) / float(SAMPLES - 1));

        vec2 sampleUV = center + (toCenter * (1.0 - distortionStrength * dist * dist)) * scale;
        sampleUV = clamp(sampleUV, 0.0, 1.0);

        float ca_current = (Intensity * CA_strength) + (Heartbeat * 0.02);
        float aberration = ca_current * dist * float(i);

        vec2 aberrR = clamp(sampleUV + (toCenter * aberration), 0.0, 1.0);
        vec2 aberrB = clamp(sampleUV - (toCenter * aberration), 0.0, 1.0);

        float r = texture(InSampler, aberrR).r;
        float g = texture(InSampler, sampleUV).g;
        float b = texture(InSampler, aberrB).b;

        color += vec3(r, g, b);
        totalWeight += 1.0;
    }

    color /= totalWeight;
    float currentVignette = Vignette;
    float vigFactor = 1.0 - (dist * currentVignette);
    vigFactor = clamp(vigFactor, 0.1, 1.1);

    vec3 processedColor = color * vigFactor;

    float des = clamp(Desaturation, 0.0, 1.0);
    if (des > 0.001) {
        float lum = dot(processedColor, vec3(0.2126, 0.7152, 0.0722));
        processedColor = mix(processedColor, vec3(lum), des);
    }

    vec3 finalColor = mix(texture(InSampler, texCoord).rgb, processedColor, masterAlpha);
    fragColor = vec4(finalColor, 1.0);
}
