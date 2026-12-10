float roundedBoxSDF(vec2 pos, vec4 rect, vec4 radii) { // radii = tl, tr, br, bl; y points down
    vec2 halfSize = (rect.zw - rect.xy) * 0.5;
    vec2 relCenter = pos - (rect.xy + rect.zw) * 0.5; // pixel pos relative to the center
    // if LEFT { if TOP tl else bl } else { if TOP tr else br}
    float radius = relCenter.x < 0.0 ? (relCenter.y < 0.0 ? radii.x : radii.w) : (relCenter.y < 0.0 ? radii.y : radii.z);
    vec2 dist = abs(relCenter) - halfSize + radius; // overshoot of the box shrunk by radius
    // signed distance to the rounded edge: < 0 inside, > 0 outside
    return min(max(dist.x, dist.y), 0.0) + length(max(dist, 0.0)) - radius;
}

float clipCoverage(vec2 pos, vec4 rect, vec4 radii) {
    if (rect.z <= rect.x) return 1.0; // if x1 <= x0: empty clip
    float dist = roundedBoxSDF(pos, rect, radii);
    return clamp(0.5 - dist / max(fwidth(dist), 1e-4), 0.0, 1.0); // coverage: 1 inside, 0 outside, ~1 px fade
}