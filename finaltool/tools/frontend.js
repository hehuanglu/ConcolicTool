const $=id=>document.getElementById(id); let upload=null, uploadedSource='', busy=false, generation=0, algorithmsReady=false;
function node(tag,text,parent){const n=document.createElement(tag);n.textContent=text;if(parent)parent.append(n);return n;}
async function api(url,body){const r=await fetch(url,body?{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(body)}:{});const j=await r.json();if(!r.ok)throw Error(j.error||r.statusText);return j;}
function selectedMethod(){return upload&&upload.methods.find(m=>m.signature===$('method').value);}
function buttons(){const m=selectedMethod();$('file').disabled=busy;$('example').disabled=busy;$('instance-example').disabled=busy;$('run').disabled=busy||!m||!!m.limitation||!algorithmsReady;$('method').disabled=busy||!upload||!upload.methods.length;$('coverage').disabled=busy;$('exploration').disabled=busy||!algorithmsReady;}
function choice(){const m=selectedMethod();$('limitation').textContent=m&&m.limitation?'Không thể Run method này: '+m.limitation:'';buttons();}
async function loadFile(filename,content){const current=++generation;busy=true;upload=null;uploadedSource='';buttons();$('result').replaceChildren();$('status').textContent='Đang đọc file và xác định method…';$('method').replaceChildren();$('limitation').textContent='';try{const u=await api('/api/upload',{filename,content});if(current!==generation)return;upload=u;uploadedSource=content;for(const m of u.methods){const o=node('option',m.label,$('method'));o.value=m.signature;}$('source').textContent='File: '+u.filename+'\nBản lưu: '+u.sourcePath+'\nSHA-256: '+u.sha256;choice();const runnable=u.methods.filter(m=>!m.limitation).length;$('status').textContent=u.methods.length?'Đã đọc file: '+u.methods.length+' method; '+runnable+' method có thể Run.':'Không tìm thấy method.';if(u.diagnostics.length)node('pre','Diagnostic của file (engine có thể chưa hỗ trợ):\n'+u.diagnostics.join('\n'),$('result'));}catch(e){$('status').textContent='Không đọc được file: '+e.message;}finally{busy=false;buttons();}}
$('file').addEventListener('change',async()=>{const f=$('file').files[0];if(!f)return;if(f.size>1048576){$('status').textContent='File vượt giới hạn 1 MiB.';return;}await loadFile(f.name,await f.text());});
$('example').onclick=async()=>{try{const x=await api('/api/example');await loadFile(x.filename,x.content);}catch(e){$('status').textContent=e.message;}};
$('instance-example').onclick=async()=>{try{const x=await api('/api/example/instance-void');await loadFile(x.filename,x.content);}catch(e){$('status').textContent=e.message;}};
$('method').onchange=choice;
api('/api/exploration').then(catalog=>{const select=$('exploration');select.replaceChildren();for(const entry of catalog.algorithms){const option=node('option',entry.explorationAlgorithm,select);option.value=entry.explorationAlgorithm;}select.value=catalog.default;algorithmsReady=true;buttons();}).catch(error=>{$('status').textContent='Không đọc được thuật toán: '+error.message;});
function table(parent,title,headers,rows){if(!rows.length)return;node('h2',title,parent);const t=node('table','',parent),head=node('tr','',node('thead','',t));headers.forEach(h=>node('th',h,head));const b=node('tbody','',t);for(const row of rows){const tr=node('tr','',b);row.forEach(x=>node('td',x==null?'N/A':String(x),tr));}}
function pct(x){return x==null?'N/A':x.toFixed(2)+'%';}
function render(job){const p=$('result');p.replaceChildren();if(!job.report){node('pre',job.error||'Báo cáo chưa được tạo; xem log.',p);return;}const report=job.report,r=report.result,mem=report.telemetry.memory;node('h2','Kết quả',p);node('p','Method: '+report.method,p);node('p','Exploration: '+report.explorationAlgorithm,p);node('p','Loại test: '+report.coverageMode+' · Process: '+(r.stages.process||'NOT_RUN')+' · Coverage: '+r.coverage.status,p);node('p','Cạnh CFG: '+pct(r.coverage.percent)+(r.coverage.total==null?'':' ('+r.coverage.covered+'/'+r.coverage.total+')'),p);if(report.coverageMode==='MCDC')node('p','Masking MC/DC: '+pct(r.mcdc.percent)+' · Cặp điều kiện: '+r.mcdc.covered+'/'+r.mcdc.total,p);node('p','Tổng quy trình: '+report.telemetry.workflowSeconds.toFixed(3)+' giây · RAM đỉnh RSS lấy mẫu: '+(mem.peakTreeRssBytes==null?'Không đo được':(mem.peakTreeRssBytes/1048576).toFixed(2)+' MiB')+' · Tổng thời gian gọi source: '+(r.targetTiming.totalNanos==null?r.targetTiming.status:(r.targetTiming.totalNanos/1e6).toFixed(6)+' ms'),p);node('p','RAM là tổng RSS lấy mẫu của process và process con, có thể đếm shared pages nhiều lần. Thời gian method đo trên Java gốc, cold JVM; không gồm compile hoặc JVM startup. Coverage N/A nghĩa là chưa đo, không phải 0%.',p);
if(r.explorationStopReason==='TIME_LIMIT')node('p','Đã hết ngân sách exploration 120 giây. Hiển thị các test đã xác minh; kết quả partial.',p);
if(r.diagnostics.length||report.errors.length)node('pre',r.diagnostics.concat(report.errors).join('\n'),p);if(!r.tests.length)node('p','Không có test sinh được.',p);
table(p,'Các test sinh được',['Test','Lời gọi','Kết quả dự kiến','Replay / trace','Thời gian (ns)'],r.tests.map(t=>[t.id,t.invocation,t.predictedOutcome,t.replay+' / '+t.branchTrace,t.targetInvocationNanos]));
table(p,'Nhánh đã phủ và chưa phủ',['Vị trí','Source','Cạnh','Trạng thái','Test phủ'],r.branches.map(b=>[(b.source.file||'')+':'+(b.source.line||'?'),b.source.snippet||'',b.kind,b.status,b.witnessTests.join(', ')]));
table(p,'Masking MC/DC',['Điều kiện','Trạng thái','Cặp test'],r.mcdc.conditions.map(c=>[c.conditionId,c.status,c.witnessPair.join(' ↔ ')]));
node('p','Thư mục kết quả: '+job.outputPath,p);for(const [file,label] of [['report.md','Báo cáo Markdown'],['report.json','Báo cáo JSON'],['artifacts.zip','Tải toàn bộ kết quả']]){const a=node('a',label,p);a.href='/api/jobs/'+job.id+'/files/'+file;a.target='_blank';}
const d=node('details','',p);node('summary','Trạng thái từng stage và giới hạn',d);node('pre',JSON.stringify(r.stages,null,2)+'\n'+r.coverage.scope+'\nMC/DC: observed pairs, không phải chứng minh infeasible. Oracle và fullM2 giữ trạng thái thực của engine.',d);renderCfg(report,p,uploadedSource,upload&&upload.filename);}
$('run').onclick=async()=>{busy=true;buttons();$('result').replaceChildren();$('status').textContent='Đang gửi lượt chạy…';try{const started=await api('/api/run',{uploadId:upload.id,method:$('method').value,coverage:$('coverage').value,exploration:$('exploration').value});while(true){const job=await api('/api/jobs/'+started.id);$('status').textContent=job.status==='QUEUED'?'Đang chờ…':job.status==='RUNNING'?'Đang build, sinh input và replay…':job.status==='DONE'?'Hoàn thành.':'Lượt chạy kết thúc với lỗi hoặc feature chưa hỗ trợ.';if(['DONE','FAILED'].includes(job.status)){render(job);break;}await new Promise(r=>setTimeout(r,1000));}}catch(e){$('status').textContent='Lỗi: '+e.message;}finally{busy=false;buttons();}};
/* ── CFG visualization (local SVG; deliberately has no CDN dependency) ── */
function cfgTrunc(s, n) {
  if (!s) return '';
  s = s.replace(/\s+/g, ' ').trim();
  return s.length > n ? s.substring(0, n - 1) + '…' : s;
}
function svgEl(tag, attrs) { var e=document.createElementNS('http://www.w3.org/2000/svg',tag); Object.keys(attrs||{}).forEach(function(k){e.setAttribute(k,attrs[k]);}); return e; }
function edgeStyle(e) { if(e.kind==='BACK')return {color:'#397de0'}; if(!e.isGoal)return {color:'#aeb9c7'}; if(e.witnessed===true)return {color:'#0f9d72'}; if(e.witnessed===false)return {color:'#e05454',dash:'7 5'}; return {color:'#d39b42',dash:'3 4'}; }
function nodeColor(kind) { return {ENTRY:'#3f8fd2',EXIT:'#3aaa83',THROW:'#e06c7f',DECISION:'#8d7de8',LOOP:'#397de0',DO_LOOP:'#397de0',SWITCH:'#bd70cc',RETURN:'#4caf7a',JUMP:'#a7b4c4'}[kind]||'#7088a3'; }
function parenText(source,open) {
  var depth=0,quote='',escaped=false,lineComment=false,blockComment=false;
  for(var i=open;i<source.length;i++) {var ch=source[i],next=source[i+1];
    if(lineComment){if(ch==='\n')lineComment=false;continue;}
    if(blockComment){if(ch==='*'&&next==='/'){blockComment=false;i++;}continue;}
    if(quote){if(escaped)escaped=false;else if(ch==='\\')escaped=true;else if(ch===quote)quote='';continue;}
    if(ch==='/'&&next==='/'){lineComment=true;i++;continue;} if(ch==='/'&&next==='*'){blockComment=true;i++;continue;}
    if(ch==='"'||ch==="'"){quote=ch;continue;} if(ch==='(')depth++;else if(ch===')'&&--depth===0)return source.slice(open+1,i);
  }
  return '';
}
function splitForHeader(header) {
  var pieces=[],start=0,depth=0,quote='',escaped=false;
  for(var i=0;i<header.length;i++){var ch=header[i];if(quote){if(escaped)escaped=false;else if(ch==='\\')escaped=true;else if(ch===quote)quote='';continue;}if(ch==='"'||ch==="'"){quote=ch;continue;}if(ch==='(')depth++;else if(ch===')')depth--;else if(ch===';'&&depth===0){pieces.push(header.slice(start,i).trim());start=i+1;}}
  pieces.push(header.slice(start).trim());return pieces;
}
function conditionText(n) {
  var s=(n.source&&n.source.snippet||'').trim(), lower=s.toLowerCase(), open=s.indexOf('('), header='';
  if(n.kind==='LOOP'&&/^for\s*\(/i.test(s)){header=parenText(s,open);var parts=splitForHeader(header);return (parts[1]||'true').trim()||'true';}
  if(n.kind==='LOOP'&&/^while\s*\(/i.test(s))return parenText(s,open).trim();
  if(n.kind==='DO_LOOP') {var at=lower.lastIndexOf('while');open=s.indexOf('(',at);if(at>=0&&open>=0)return parenText(s,open).trim();}
  if(n.kind==='DECISION'&&/^if\s*\(/i.test(s))return parenText(s,open).trim();
  var depth=0,quote='',escaped=false;
  for(var i=0;i<s.length;i++){var ch=s[i];if(quote){if(escaped)escaped=false;else if(ch==='\\')escaped=true;else if(ch===quote)quote='';continue;}if(ch==='"'||ch==="'"){quote=ch;continue;}if(ch==='(')depth++;else if(ch===')')depth--;else if(ch==='?'&&depth===0)return s.slice(0,i).trim();}
  return s;
}
function nodeDetail(n) { var s=n.source||{}, detail=(n.kind==='DECISION'||n.kind==='LOOP'||n.kind==='DO_LOOP')?conditionText(n):(s.snippet||'Không có source mapping'); return 'NODE · '+n.kind+'\n'+(detail||'Không có condition/source mapping'); }
function edgeDetail(e) { var status=!e.isGoal?'Không tính vào độ phủ':e.witnessed===true?'Đã phủ':e.witnessed===false?'Chưa phủ':'Chưa có kết quả'; return 'EDGE · '+e.kind+'\n'+status+(e.witnessTests&&e.witnessTests.length?'\nTest đi qua: '+e.witnessTests.join(', '):''); }
function attachTip(target, text, tip) { target.addEventListener('click',function(e){e.stopPropagation();if(tip._active===target){tip.hidden=true;tip._active=null;return;}tip._active=target;tip.textContent=text;tip.style.left=(e.clientX+14)+'px';tip.style.top=(e.clientY+14)+'px';tip.hidden=false;}); }
function rankedPositions(g) {
  // Remove visual feedback arcs before ranking. CONTINUE can also close a
  // cycle, so excluding only BACK makes the old relaxation inflate ranks.
  var nodes=new Map(g.nodes.map(function(n){return [n.id,n];})), outgoing=new Map(), incoming=new Map(), state=new Map(), feedback=new Set();
  g.nodes.forEach(function(n){outgoing.set(n.id,[]);incoming.set(n.id,[]);});
  g.edges.forEach(function(e){if(nodes.has(e.from)&&nodes.has(e.to))outgoing.get(e.from).push(e);});
  function visit(id){state.set(id,1);outgoing.get(id).forEach(function(e){if(e.kind==='BACK'||state.get(e.to)===1){feedback.add(e.id);return;}if(!state.has(e.to))visit(e.to);});state.set(id,2);}
  if(nodes.has(g.entry))visit(g.entry);
  g.nodes.forEach(function(n){if(!state.has(n.id))visit(n.id);});
  var forward=g.edges.filter(function(e){return nodes.has(e.from)&&nodes.has(e.to)&&!feedback.has(e.id);}), ranks=new Map(), degree=new Map();
  g.nodes.forEach(function(n){ranks.set(n.id,0);degree.set(n.id,0);});
  forward.forEach(function(e){degree.set(e.to,degree.get(e.to)+1);incoming.get(e.to).push(e.from);});
  var queue=g.nodes.filter(function(n){return degree.get(n.id)===0;}).map(function(n){return n.id;});
  for(var index=0;index<queue.length;index++){var id=queue[index];outgoing.get(id).forEach(function(e){if(feedback.has(e.id))return;ranks.set(e.to,Math.max(ranks.get(e.to),ranks.get(id)+1));degree.set(e.to,degree.get(e.to)-1);if(degree.get(e.to)===0)queue.push(e.to);});}
  var groups=new Map();g.nodes.forEach(function(n){var rank=ranks.get(n.id);if(!groups.has(rank))groups.set(rank,[]);groups.get(rank).push(n);});
  var keys=Array.from(groups.keys()).sort(function(a,b){return a-b;}), order=new Map(), feedbackEnds=new Set();
  g.edges.forEach(function(e){if(feedback.has(e.id)){feedbackEnds.add(e.from);feedbackEnds.add(e.to);}});
  // Keep children near their parents instead of placing every rank in ID order.
  keys.forEach(function(rank){var list=groups.get(rank);function center(n){var parents=incoming.get(n.id);return parents.length?parents.reduce(function(sum,id){return sum+(order.get(id)||0);},0)/parents.length:0;}list.sort(function(a,b){return Number(feedbackEnds.has(a.id))-Number(feedbackEnds.has(b.id))||center(a)-center(b);});list.forEach(function(n,i){order.set(n.id,(i+.5)/list.length);});});
  var columns=Math.max.apply(null,Array.from(groups.values()).map(function(list){return list.length;})), mainWidth=Math.max(700,(columns+1)*230), positions={},halfWidths={},halfHeights={};
  keys.forEach(function(rank,row){var list=groups.get(rank);list.forEach(function(n,i){positions[n.id]={x:70+mainWidth*(i+1)/(list.length+1),y:55+row*155,rank:rank};halfWidths[n.id]=n.kind==='SWITCH'?108:/DECISION|LOOP|DO_LOOP/.test(n.kind)?32:24;halfHeights[n.id]=n.kind==='SWITCH'?40:/DECISION|LOOP|DO_LOOP/.test(n.kind)?22:/ENTRY|EXIT|THROW/.test(n.kind)?24:20;});});
  // Give every feedback/long edge its own outside lane; no lane crosses a node.
  var lanes=new Map(), laneCount=0;g.edges.forEach(function(e){var a=positions[e.from],b=positions[e.to];if(a&&b&&(feedback.has(e.id)||b.rank-a.rank>1))lanes.set(e.id,70+mainWidth+38+laneCount++*22);});
  return {positions:positions,lanes:lanes,halfWidths:halfWidths,halfHeights:halfHeights,width:70+mainWidth+Math.max(70,laneCount*22+60),height:Math.max(170,keys.length*155+10)};
}
function cfgEdgePath(e, layout) {
  var a=layout.positions[e.from],b=layout.positions[e.to],lane=layout.lanes.get(e.id);
  if(lane!=null){
    var points=Object.values(layout.positions), blocked=function(p){return points.some(function(other){return other.x>p.x&&Math.abs(other.y-p.y)<32;});};
    if(!blocked(a)&&!blocked(b))return 'M '+(a.x+layout.halfWidths[e.from])+' '+a.y+' H '+lane+' V '+b.y+' H '+(b.x+layout.halfWidths[e.to]);
    // Extra clearance only when a horizontal side port would hit a sibling.
    return 'M '+a.x+' '+(a.y+layout.halfHeights[e.from])+' V '+(a.y+layout.halfHeights[e.from]+12)+' H '+lane+' V '+(b.y-layout.halfHeights[e.to]-12)+' H '+b.x+' V '+(b.y-layout.halfHeights[e.to]);
  }
  var mid=(a.y+b.y)/2,fromY=a.y+layout.halfHeights[e.from],toY=b.y-layout.halfHeights[e.to];
  return 'M '+a.x+' '+fromY+' C '+a.x+' '+mid+', '+b.x+' '+mid+', '+b.x+' '+toY;
}
function localCfgSvg(g, tip) {
  var layout=rankedPositions(g), positions=layout.positions, svg=svgEl('svg',{viewBox:'0 0 '+layout.width+' '+layout.height,role:'img','aria-label':'Control Flow Graph; click a node or edge for details'}), defs=svgEl('defs');
  [['arrow','#aeb9c7'],['arrowCovered','#0f9d72'],['arrowMissed','#e05454'],['arrowBack','#397de0']].forEach(function(x){var marker=svgEl('marker',{id:x[0],markerWidth:7,markerHeight:7,refX:6,refY:3.5,orient:'auto',markerUnits:'strokeWidth'});marker.append(svgEl('path',{d:'M0,0 L7,3.5 L0,7 z',fill:x[1]}));defs.append(marker);});svg.append(defs);
  g.edges.forEach(function(e){var a=positions[e.from],b=positions[e.to];if(!a||!b)return;var st=edgeStyle(e), group=svgEl('g',{class:'cfg-edge'}), coverageEdge=e.isGoal&&typeof e.witnessed==='boolean', marker=e.kind==='BACK'?'arrowBack':st.color==='#0f9d72'?'arrowCovered':st.color==='#e05454'?'arrowMissed':'arrow', path=svgEl('path',{d:cfgEdgePath(e,layout),fill:'none',stroke:st.color,'stroke-width':e.kind==='BACK'||coverageEdge?'2.8':'1.7','stroke-linejoin':'round','marker-end':'url(#'+marker+')'});if(st.dash)path.setAttribute('stroke-dasharray',st.dash);group.append(path);attachTip(group,edgeDetail(e),tip);svg.append(group);});
  g.nodes.forEach(function(n){var p=positions[n.id],group=svgEl('g',{class:'cfg-node'}),color=nodeColor(n.kind),isDecision=n.kind==='DECISION',isSwitch=n.kind==='SWITCH',isLoop=n.kind==='LOOP'||n.kind==='DO_LOOP',isTerminal=/ENTRY|EXIT|THROW/.test(n.kind);var shape=isDecision?svgEl('polygon',{points:p.x+','+(p.y-22)+' '+(p.x+32)+','+p.y+' '+p.x+','+(p.y+22)+' '+(p.x-32)+','+p.y,fill:color,stroke:'#fff','stroke-width':3}):isSwitch?svgEl('polygon',{points:p.x+','+(p.y-40)+' '+(p.x+108)+','+p.y+' '+p.x+','+(p.y+40)+' '+(p.x-108)+','+p.y,fill:color,stroke:'#fff','stroke-width':3}):isLoop?svgEl('rect',{x:p.x-32,y:p.y-22,width:64,height:44,rx:14,fill:color,stroke:'#fff','stroke-width':3}):svgEl(isTerminal?'circle':'rect',isTerminal?{cx:p.x,cy:p.y,r:22,fill:color,stroke:'#fff','stroke-width':3}:{x:p.x-24,y:p.y-18,width:48,height:36,rx:11,fill:color,stroke:'#fff','stroke-width':3});group.append(shape);
    var icon=svgEl('text',{x:p.x,y:p.y+5,'font-size':15,'font-weight':'700','text-anchor':'middle',fill:'#fff'});icon.textContent=n.kind==='ENTRY'?'▶':n.kind==='EXIT'?'■':n.kind==='THROW'?'!':isSwitch?'≋':isDecision?'?':isLoop?'↻':n.kind==='RETURN'?'↵':'•';group.append(icon);
    attachTip(group,nodeDetail(n),tip);svg.append(group);});return svg;
}
function installCfgZoom(viewport, svg, controls, tip) {
  const box=svg.getAttribute('viewBox').split(/\s+/).map(Number), width=box[2], height=box[3];
  const fit=Math.min(1,Math.max(1,viewport.clientWidth-24)/width);
  let scale=fit, gestureScale=fit;
  const label=node('span','',controls);
  function zoom(next, x, y) {
    next=Math.max(.1,Math.min(4,next));
    const rect=viewport.getBoundingClientRect();
    const px=x==null?viewport.clientWidth/2:x-rect.left;
    const py=y==null?viewport.clientHeight/2:y-rect.top;
    const gx=(viewport.scrollLeft+px-12)/scale, gy=(viewport.scrollTop+py-12)/scale;
    scale=next;svg.style.width=width*scale+'px';svg.style.height=height*scale+'px';
    viewport.scrollLeft=gx*scale-px+12;viewport.scrollTop=gy*scale-py+12;
    label.textContent=Math.round(scale*100)+'%';tip.hidden=true;
  }
  for(const [text,action] of [['−',()=>zoom(scale/1.2)],['+',()=>zoom(scale*1.2)],['Vừa khung',()=>{zoom(fit);viewport.scrollLeft=0;viewport.scrollTop=0;}]]) {
    const button=node('button',text,controls);button.type='button';
    button.setAttribute('aria-label',text==='−'?'Thu nhỏ CFG':text==='+'?'Phóng to CFG':text);button.onclick=action;
  }
  viewport.addEventListener('wheel',event=>{
    if(!event.ctrlKey)return;
    event.preventDefault();
    const delta=event.deltaY*(event.deltaMode===1?16:event.deltaMode===2?viewport.clientHeight:1);
    zoom(scale*Math.exp(-delta*.01),event.clientX,event.clientY);
  },{passive:false});
  viewport.addEventListener('gesturestart',event=>{event.preventDefault();gestureScale=scale;},{passive:false});
  viewport.addEventListener('gesturechange',event=>{event.preventDefault();zoom(gestureScale*event.scale,event.clientX,event.clientY);},{passive:false});
  viewport.addEventListener('gestureend',event=>event.preventDefault(),{passive:false});
  zoom(fit);viewport.scrollLeft=0;viewport.scrollTop=0;
}
function renderCfg(report, parent, sourceText, filename) {
  var g = report.result.cfgGraph;
  if (!g || !g.nodes || !g.nodes.length) return;
  if(sourceText){var sourceBox=document.createElement('section');sourceBox.className='cfg-source-panel';node('h3','Mã nguồn được kiểm thử'+(filename?' · '+filename:''),sourceBox);var pre=node('pre','',sourceBox),code=node('code',sourceText,pre);parent.appendChild(sourceBox);}
  node('h2', 'Control Flow Graph', parent);
  var c = document.createElement('div');
  c.className = 'cfg-container';
  parent.appendChild(c);
  var tip=document.createElement('div');tip.className='cfg-tooltip';tip.hidden=true;c.appendChild(tip);
  c.addEventListener('click',function(){tip.hidden=true;tip._active=null;});
  var svg = localCfgSvg(g, tip);
  c.appendChild(svg);
  var controls=node('div','',parent);controls.className='cfg-zoom-controls';
  installCfgZoom(c,svg,controls,tip);
  node('p','Chụm/mở hai ngón trên touchpad để thu/phóng CFG; vuốt hai ngón để di chuyển.',parent);
  var lg = document.createElement('div');
  lg.className = 'cfg-legend';
  lg.innerHTML='<span class="cfg-key"><i class="covered"></i>Goal đã phủ</span><span class="cfg-key"><i class="missed"></i>Goal chưa phủ</span><span class="cfg-key"><i style="border-color:#397de0"></i>Back-edge</span><span class="cfg-key"><i></i>Luồng không tính vào độ phủ</span><span class="cfg-key"><i class="node"></i>Bấm node/edge để xem chi tiết</span>';
  parent.appendChild(lg);
}
