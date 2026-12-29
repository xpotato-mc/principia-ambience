                    // Preserve the original light path and transmission through glass.
                    if(vesperAmbienceFire.w>0. && all(equal(lamp,ivec3(floor(gridPos(vesperAmbienceFire.xyz)))))){
                        float level=mix(1.,vesperAmbienceFire.w,1.-smoothstep(8.,10.,length(vesperAmbienceFire.xyz)));
                        hue*=level*vec3(1.,1.+.12*(level-1.),1.+.30*(level-1.));
                    }
