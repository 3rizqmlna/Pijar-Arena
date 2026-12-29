precision mediump float;
varying vec3 local;
varying vec3 surface;
varying vec3 eye;
varying float kind;
uniform float flash;
uniform float skin;
float rough(vec2 p) {
    vec3 p3=fract(p.xyx*vec3(.1031,.11369,.13787));
    p3+=dot(p3,p3.yzx+19.19);
    return fract((p3.x+p3.y)*p3.z);
}
void main(){
    vec3 n=normalize(surface),v=normalize(eye);
    if(dot(n,v)<0.)n=-n;
    vec3 r=reflect(-v,n);
    float edge=pow(1.-clamp(dot(n,v),0.,1.),3.);
    float dust=rough(floor((local.xy+local.z*vec2(.57,.30))*161.));
    float brush=sin(local.z*2.+local.y*442.+local.x*140.);
    vec3 base=vec3(.095,.105,.103);
    float metal=.66;
    if(kind>8.5){base=vec3(.25,.28,.16);metal=.23;}
    else if(kind>7.5){base=vec3(1.,.88,.53);metal=.16;}
    else if(kind>6.5){base=vec3(.56,.104,.064);metal=.17;}
    else if(kind>5.5){
        float rad=length(vec2(local.x,local.y-1.68));
        vec3 glass=mix(vec3(.019,.051,.075),vec3(.048,.325,.319),smoothstep(-.36,.68,r.y));
        glass+=vec3(.12,.095,.23)*smoothstep(.39,.78,rad);
        glass+=vec3(.75,.85,.98)*.63*pow(max(0.,1.-abs(local.x+local.y*.64-1.34)),19.);
        glass+=vec3(.35,.65,.8)*pow(max(0.,1.-abs(rad-.69)),78.);
        gl_FragColor=vec4(glass,1.);return;
    }
    else if(kind>4.5){base=vec3(.073,.073,.064);metal=.13;}
    else if(kind>3.5){
        float vein=local.y*16.+local.x*7.2+sin(local.z*1.2+local.y*4.)*1.7+sin(local.x*8.-local.z*.46);
        float grain=.48+.18*sin(vein)+.095*sin(2.7*vein)+.07*sin(7.*vein)+.12*dust;
        base=mix(vec3(.195,.055,.016),vec3(.69,.36,.141),grain);
        metal=.13;
    }
    else if(kind>2.5){base=vec3(.674,.425,.166);metal=.95;}
    else if(kind>1.5){base=vec3(.406,.434,.436);metal=.96;}
    else if(kind>.5){base=vec3(.175,.199,.21);metal=.86;}
    if(skin>.5 && kind<1.5){
        vec3 enamel=skin<1.5 ? vec3(.065,.195,.41) : skin<2.5 ? vec3(.51,.232,.123) : skin<3.5 ? vec3(.64,.72,.78) : skin<4.5 ? vec3(.055,.39,.78) : vec3(.83,.19,.055);
        float band=step(.86,fract(local.z*.62+local.y*.47));
        base=mix(base,enamel,(kind>.5?.82:.44)-band*.26);
    }
    vec3 light=normalize(vec3(-.46,.89,.21));
    float diffuse=max(0.,dot(n,light));
    float hemi=.5+.5*n.y;
    float highlight=pow(max(0.,dot(r,light)),18.)*.63+pow(max(0.,dot(r,light)),72.)*.76;
    float sky=pow(max(0.,1.-abs(r.y-.39)),8.)*.43+.20*max(0.,r.y);
    float stripe=pow(max(0.,1.-abs(r.x-.64)),13.)*.21;
    vec3 shine=mix(vec3(.81,.90,.98),base,.42);
    vec3 col=base*(.38+.45*hemi+.58*diffuse);
    col+=shine*(highlight+sky+stripe+edge*.52)*metal;
    col+=vec3(1.,.67,.29)*(.16*max(0.,-n.y)+flash*.86*max(0.,-n.z));
    col+=.038*(dust-.5)+metal*.012*brush;
    gl_FragColor=vec4(col,1.);
}
