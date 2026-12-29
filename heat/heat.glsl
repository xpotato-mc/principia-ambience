uniform vec4 vesperHeat0, vesperHeat1, vesperHeat2, vesperHeat3;
void hotAir(vec4 src, vec3 ray, float surface, inout vec2 offset) {
    if(src.w<=0.)return;
    vec3 scale=vec3(1.,.55,1.);
    vec3 dir=ray*scale;
    float along=dot(src.xyz*scale,dir)/dot(dir,dir);
    if(along<.15 || along>=surface)return;
    vec3 delta=(ray*along-src.xyz)/src.w;
    float d=length(delta*scale);
    if(d>=1.)return;
    float mask=(1.-smoothstep(.12,1.,d))*(1.-smoothstep(6.,9.,along));
    mask*=smoothstep(0.,src.w,surface-along)*smoothstep(.15,.65,along);
    vec2 p=vec2(dot(delta.xz,vec2(.73,.68)),delta.y);
    float a=p.y*7.-frameTimeCounter*9.+2.*sin(3.*p.x+frameTimeCounter*2.);
    float b=p.y*13.-frameTimeCounter*15.+p.x*5.+.8*sin(a);
    vec2 wave=vec2(.66*sin(a)+.34*sin(b),.26*cos(b-.4*a));
    offset+=mask*wave*min(.0032,.009*src.w/max(.7,along));
}
