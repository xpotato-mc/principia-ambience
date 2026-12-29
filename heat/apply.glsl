    if(vesperHeat0.w>0. && isEyeInWater==0 && vesperImmersion<.001){
        float z0=texture(depthtex0,uv).r;
        vec4 scenePoint=gbufferProjectionInverse*vec4(uv*2.-1.,z0*2.-1.,1.);
        float surface=length(scenePoint.xyz)/max(scenePoint.w,1e-6);
        vec3 ray=mat3(gbufferModelViewInverse)*normalize(scenePoint.xyz);
        vec2 shift=vec2(0.);
        hotAir(vesperHeat0,ray,surface,shift);
        hotAir(vesperHeat1,ray,surface,shift);
        hotAir(vesperHeat2,ray,surface,shift);
        hotAir(vesperHeat3,ray,surface,shift);
        if(dot(shift,shift)>1e-10){
            vec2 target=clamp(uv+clamp(shift,vec2(-.0035),vec2(.0035)),.001,.999);
            float z1=texture(depthtex0,target).r;
            vec4 other=gbufferProjectionInverse*vec4(target*2.-1.,z1*2.-1.,1.);
            float distance1=length(other.xyz)/max(other.w,1e-6);
            if(abs(distance1-surface)<max(.035,.04*surface))color.rgb=texture(colortex0,target).rgb;
        }
    }
