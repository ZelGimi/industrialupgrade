#version 330
uniform sampler2D Scene;
uniform sampler2D Plasma;
layout(std140) uniform TeleportInfo {
    vec4 ResolutionStrengthTime;
    vec4 TintMotion;
    vec4 TransitQuality;
};
#define Resolution ResolutionStrengthTime.xy
#define Strength ResolutionStrengthTime.z
#define Time ResolutionStrengthTime.w
#define Tint TintMotion.xyz
#define Motion TintMotion.w
#define Transit TransitQuality.x
#define Quality int(TransitQuality.y)
in vec2 texCoord;
#define uv texCoord
out vec4 fragColor;
float hash(vec2 p){return fract(sin(dot(p,vec2(127.1,311.7)))*43758.5453);}
float noise(vec2 p){vec2 i=floor(p),f=fract(p);f=f*f*(3.-2.*f);return mix(mix(hash(i),hash(i+vec2(1,0)),f.x),mix(hash(i+vec2(0,1)),hash(i+vec2(1,1)),f.x),f.y);}
vec3 sampleScene(vec2 p){return texture(Scene,clamp(p,vec2(.001),vec2(.999))).rgb;}
void main(){
    vec2 aspect=vec2(Resolution.x/Resolution.y,1.0);
    vec2 p=(uv-.5)*aspect;float r=max(length(p),.003);vec2 dir=p/r;
    float angle=atan(p.y,p.x), time=Time*Motion;
    float wave=sin(38.*r-4.*time+noise(p*9.)*2.);
    float lens=Strength*Motion*(.019*wave*exp(-r*3.)+.017*exp(-((r-.22)*6.)*((r-.22)*6.)));
    vec2 offset=dir*lens/aspect;
    vec2 pos=uv+offset;
    float ca=Strength*Motion*.0045*(.4+r);
    vec3 scene=vec3(sampleScene(pos+dir*ca/aspect).r,sampleScene(pos).g,sampleScene(pos-dir*ca/aspect).b);
    // Radial blur is a real sampling pass, not a colored screen overlay.
    if(Quality>=2 && Motion>.5){
        vec3 sum=scene;
        for(int i=1;i<=6;i++)sum+=sampleScene(pos-(uv-.5)*float(i)*.008*Strength*(.4+.6*Transit));
        scene=mix(scene,sum/7.,Strength*.55);
    }
    // Bright-pass bloom: sample neighboring bright pixels in the actual copied scene.
    vec3 glow=vec3(0);float weight=0;
    for(int i=0;i<8;i++){
        float a=float(i)*.785398;
        vec2 d=vec2(cos(a),sin(a));
        vec3 c=sampleScene(pos+d*(Quality>=2?7.:4.)/Resolution);
        glow+=max(c-vec3(.60),0.);weight+=1.;
        if(Quality>=2){c=sampleScene(pos+d*16./Resolution);glow+=max(c-vec3(.68),0.);weight+=1.;}
    }
    float spiral=pow(max(0.,sin(angle*4.+r*34.-time*2.+noise(p*12.)*4.)),9.);
    float cloud=noise(vec2(angle*3.,r*18.-time))*texture(Plasma,vec2(angle/6.283185*3.,r*2.-time*.1)).r;
    float ring=exp(-((r-.13-.05*Strength)*19.)*((r-.13-.05*Strength)*19.));
    vec3 plasma=Tint*(spiral*.17+cloud*.10)*Strength*(.35+.65*Transit)+Tint*ring*.09*Strength;
    fragColor=vec4(clamp(scene+glow/max(weight,1.)*Strength*.75+plasma,0.,1.),1.);
}
