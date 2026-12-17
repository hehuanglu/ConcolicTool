// Isolated DOM/event contract controls; no browser or external dependencies.
const fs=require('fs'),vm=require('vm'),assert=require('assert');
const source=fs.readFileSync(__dirname+'/frontend.js','utf8');
function element(){return {style:{},children:[],listeners:{},clientWidth:824,clientHeight:400,scrollLeft:0,scrollTop:0,append(x){this.children.push(x);},setAttribute(k,v){this[k]=v;},addEventListener(k,f,o){this.listeners[k]={f,o};},getBoundingClientRect(){return {left:0,top:0};}};}
const context={document:{createElement:element}};vm.createContext(context);
vm.runInContext(source.slice(source.indexOf('function installCfgZoom('),source.indexOf('function renderCfg(')),context);
context.node=(tag,text,parent)=>{const e=element();e.textContent=text;parent.append(e);return e;};
const viewport=element(),svg=element(),controls=element(),tip={hidden:false};svg.getAttribute=()=> '0 0 800 1600';
context.installCfgZoom(viewport,svg,controls,tip);
assert.equal(svg.style.width,'800px');
let prevented=false;
viewport.listeners.wheel.f({ctrlKey:false,deltaY:10,preventDefault(){prevented=true;}});
assert.equal(prevented,false);assert.equal(svg.style.width,'800px');
viewport.listeners.wheel.f({ctrlKey:true,deltaY:-20,deltaMode:0,clientX:100,clientY:100,preventDefault(){prevented=true;}});
assert(prevented);assert(parseFloat(svg.style.width)>800);assert(viewport.scrollLeft>0);
assert.equal(viewport.listeners.wheel.o.passive,false);
viewport.listeners.gesturestart.f({preventDefault(){}});
viewport.listeners.gesturechange.f({scale:100,clientX:100,clientY:100,preventDefault(){}});
assert.equal(svg.style.width,'3200px');
viewport.listeners.gesturechange.f({scale:.001,clientX:100,clientY:100,preventDefault(){}});
assert.equal(svg.style.width,'80px');
controls.children[3].onclick();assert.equal(svg.style.width,'800px');assert.equal(viewport.scrollTop,0);
assert(tip.hidden);
console.log('PASS: normal scroll, anchored pinch, Safari gesture, limits, fit, tooltip');
