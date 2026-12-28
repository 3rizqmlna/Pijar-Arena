attribute vec3 point;
attribute vec3 normal;
attribute float material;
uniform mat4 pose;
uniform mat4 lens;
varying mediump vec3 local;
varying mediump vec3 surface;
varying mediump vec3 eye;
varying mediump float kind;
void main(){
    vec4 q=pose*vec4(point,1.);
    gl_Position=lens*q;
    local=point;
    surface=mat3(pose)*normal;
    eye=-q.xyz;
    kind=material;
}
