'use strict';
const $ = id => document.getElementById(id);
const state = { code:null, equipment:[], history:[], running:false, connected:false, showHistory:false, chart:null, busy:false, pending:false, action:false };
const metrics = {temperature:{label:'Temperature',unit:'°C',warning:70,critical:85},vibration:{label:'Vibration',unit:'mm/s',warning:4.5,critical:7},voltage:{label:'Voltage',unit:'V'}};
const esc = s => String(s ?? '').replace(/[&<>"']/g, c => ({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const fmt = n => n == null ? '—' : Number(n).toFixed(1);
const time = s => s ? new Date(s).toLocaleTimeString() : '—';
const pill = (s, cls=s) => `<span class="pill ${esc(String(cls).toLowerCase())}">${esc(s)}</span>`;
async function api(url, options={}) {
  const res = await fetch(url,{cache:'no-store',signal:AbortSignal.timeout(7000),...options});
  if(!res.ok){let detail;try{detail=(await res.json()).message;}catch{}throw new Error(detail||`HTTP ${res.status}`);}
  return res.json();
}
function notice(message,error=false){$('notice').hidden=!message;$('notice').textContent=message||'';$('notice').classList.toggle('error',error);}
function setConnection(connected){state.connected=connected;$('connection').textContent=connected?'● Connected':'● Disconnected';$('connection').className=`pill ${connected?'online':'offline'}`;buttons();}
function buttons(){ $('toggle').disabled=!state.connected||state.action;$('fault').disabled=!state.connected||!state.running||!state.code||state.action;$('export').disabled=!state.history.length;$('toggle').textContent=state.running?'Pause simulation':'Resume simulation'; }
function renderFleet(){
  const fleet=$('fleet'); const focused=document.activeElement?.dataset?.code;
  fleet.innerHTML=state.equipment.map(a=>{const r=a.latest;return `<button class="asset ${a.code===state.code?'selected':''}" data-code="${esc(a.code)}" aria-pressed="${a.code===state.code}"><div class="asset-top"><span class="asset-code">${esc(a.code)}</span>${pill(r?.status||'UNKNOWN',r?.status||'neutral')}</div><h3>${esc(a.name)}</h3><div class="location">${esc(a.location)}</div><div class="readings"><div><b>${fmt(r?.temperature)}°</b><small>Temp °C</small></div><div><b>${fmt(r?.voltage)}</b><small>Voltage V</small></div><div><b>${fmt(r?.vibration)}</b><small>Vib mm/s</small></div></div></button>`;}).join('');
  if(focused) [...fleet.querySelectorAll('button')].find(b=>b.dataset.code===focused)?.focus({preventScroll:true});
  $('total').textContent=state.equipment.length;for(const s of ['normal','warning','critical'])$(s).textContent=state.equipment.filter(a=>a.latest?.status===s.toUpperCase()).length;
}
function renderAlerts(rows){
  $('alertRows').innerHTML=rows.length?rows.map(a=>{const asset=state.equipment.find(e=>e.latest?.machine===a.machine); const status=a.resolvedAt?'Resolved':a.acknowledgedAt?'Acknowledged':'Open';return `<tr><td>${esc(asset?.code||a.machine)}</td><td>${esc(a.message)} · ${fmt(a.lastValue)}</td><td>${pill(a.severity)}</td><td title="${esc(a.openedAt)}">${esc(time(a.openedAt))}</td><td>${pill(status,a.resolvedAt?'normal':'neutral')}</td><td>${a.resolvedAt||a.acknowledgedAt?'—':`<button class="button secondary ack" data-id="${Number(a.id)}">Acknowledge</button>`}</td></tr>`;}).join(''):'<tr><td colspan="6">No alerts in this view.</td></tr>';
}
function limits(metric,asset){const m=metrics[metric];return metric==='voltage'?[asset.nominalVoltage*.85,asset.nominalVoltage*.90,asset.nominalVoltage*1.10,asset.nominalVoltage*1.15]:[m.warning,m.critical];}
function plot(){
  const asset=state.equipment.find(a=>a.code===state.code);if(!asset)return;
  const metric=$('metric').value,m=metrics[metric],lines=limits(metric,asset),values=state.history.map(r=>r[metric]),labels=state.history.map(r=>time(r.recordedAt));
  $('chartTitle').textContent=`${m.label} trend`; $('selectedTitle').textContent=`${asset.code} · ${asset.name}`;
  $('chartNote').textContent=`${values.length} readings · ${m.unit} · ${metric==='voltage'?'Warning ±10%, critical ±15%':'Warning ≥ '+m.warning+', critical ≥ '+m.critical}`;
  if(window.Chart){
    const datasets=[{label:m.label,data:values,borderColor:'#42d5ba',backgroundColor:'#42d5ba20',fill:true,tension:.2,pointRadius:0,borderWidth:2},...lines.map((v,i)=>({label:metric==='voltage'?(i===0||i===3?'Critical':'Warning')+(i<2?' low':' high'):(i?'Critical':'Warning'),data:values.map(()=>v),borderColor:(metric==='voltage'?(i===0||i===3):i===1)?'#ff7588':'#f6b85d',borderDash:[5,5],pointRadius:0,borderWidth:1}))];
    if(state.chart){state.chart.data={labels,datasets};state.chart.options.scales.y.title.text=m.unit;state.chart.update('none');}
    else state.chart=new Chart($('chart'),{type:'line',data:{labels,datasets},options:{responsive:true,maintainAspectRatio:false,animation:false,interaction:{mode:'index',intersect:false},plugins:{legend:{labels:{color:'#a6b6ca',boxWidth:14,font:{size:10}}}},scales:{x:{ticks:{color:'#8c9eb6',maxTicksLimit:6},grid:{color:'#233349'}},y:{title:{display:true,text:m.unit,color:'#8c9eb6'},ticks:{color:'#8c9eb6'},grid:{color:'#233349'}}}}});
  } else drawOffline(values,lines,labels,m.unit,metric);
}
function drawOffline(values,lines,labels,unit,metric){
  const canvas=$('chart'),dpr=window.devicePixelRatio||1,w=canvas.clientWidth,h=canvas.clientHeight;if(!w||!h)return;canvas.width=w*dpr;canvas.height=h*dpr;const c=canvas.getContext('2d');c.scale(dpr,dpr);const left=44,right=w-10,top=12,bottom=h-28;let lo=Math.min(...values,...lines),hi=Math.max(...values,...lines);const pad=Math.max((hi-lo)*.12,.2);lo-=pad;hi+=pad;const y=v=>bottom-(v-lo)/(hi-lo)*(bottom-top);const x=i=>left+i/Math.max(1,values.length-1)*(right-left);c.font='10px system-ui';c.fillStyle='#8c9eb6';c.strokeStyle='#233349';for(let i=0;i<=4;i++){let v=lo+(hi-lo)*i/4;c.beginPath();c.moveTo(left,y(v));c.lineTo(right,y(v));c.stroke();c.fillText(v.toFixed(1),2,y(v)+3);}lines.forEach((v,i)=>{c.strokeStyle=(metric==='voltage'?(i===0||i===3):i===1)?'#ff7588':'#f6b85d';c.setLineDash([5,5]);c.beginPath();c.moveTo(left,y(v));c.lineTo(right,y(v));c.stroke();});c.setLineDash([]);c.strokeStyle='#42d5ba';c.lineWidth=2;c.beginPath();values.forEach((v,i)=>i?c.lineTo(x(i),y(v)):c.moveTo(x(i),y(v)));c.stroke();if(values.length){c.fillText(labels[0],left,h-7);c.textAlign='right';c.fillText(labels.at(-1),right,h-7);} $('chartNote').textContent+=' · Offline canvas renderer';
}
function renderRisk(r){$('riskScore').textContent=r.score??'—';$('riskBar').style.width=`${r.score??0}%`;$('riskBar').style.background=r.level==='HIGH'?'#ff7588':r.level==='MEDIUM'?'#f6b85d':'#42d5ba';$('riskLevel').textContent=r.level;$('riskLevel').className=`pill ${r.level==='INSUFFICIENT'?'neutral':r.level.toLowerCase()}`;$('engine').textContent=r.engine==='Python'?'Python engine':'Java fallback';$('riskDriver').textContent=`${r.driver} · ${r.samples} samples`;$('riskAction').textContent=({HIGH:'Review the asset and inspect the dominant sensor condition.',MEDIUM:'Monitor the trend and schedule an inspection if it persists.',LOW:'Continue routine monitoring.',INSUFFICIENT:'Collect more samples before assessing risk.'})[r.level]||'Review historical data.';}
function clearAnalytics(){state.history=[];if(state.chart){state.chart.destroy();state.chart=null;}else{const c=$('chart');c.getContext('2d')?.clearRect(0,0,c.width,c.height);}$('riskScore').textContent='—';$('riskBar').style.width='0';$('riskLevel').textContent='Loading';$('riskLevel').className='pill neutral';$('riskDriver').textContent='Loading selected asset';$('riskAction').textContent='';$('engine').textContent='—';buttons();}
async function refresh(){
  if(state.busy){state.pending=true;return;}state.busy=true;
  try{const d=await api('/api/dashboard');state.equipment=d.equipment;state.running=d.simulationRunning;if(!state.code&&d.equipment.length)state.code=d.equipment[0].code;if(!state.connected&&$('notice').classList.contains('error'))notice('Connection restored.');setConnection(true);$('lastUpdate').textContent=`Updated ${time(d.serverTime)} · ${state.running?'Live':'Paused'}`;renderFleet();$('alertCount').textContent=d.activeAlerts.length;
    const code=state.code,period=$('period').value,historyMode=state.showHistory;const promises=[historyMode?api('/api/alerts'):Promise.resolve(d.activeAlerts)];if(code)promises.push(api(`/api/equipment/${code}/history?limit=${period}`),api(`/api/equipment/${code}/risk`));const [alerts,history,risk]=await Promise.all(promises);if(historyMode===state.showHistory)renderAlerts(alerts);if(code===state.code&&period===$('period').value&&history){state.history=history;plot();renderRisk(risk);}buttons();
  }catch(e){setConnection(false);$('lastUpdate').textContent='Update failed · retrying';notice(`Connection or data request failed: ${e.message}`,true);}
  finally{state.busy=false;if(state.pending){state.pending=false;queueMicrotask(refresh);}}
}
async function action(url,success){if(state.action)return;state.action=true;buttons();try{await api(url,{method:'POST'});notice(success);await refresh();}catch(e){notice(e.message,true);}finally{state.action=false;buttons();}}
$('fleet').addEventListener('click',e=>{const b=e.target.closest('[data-code]');if(b&&b.dataset.code!==state.code){state.code=b.dataset.code;clearAnalytics();renderFleet();refresh();}});
$('period').addEventListener('change',()=>{clearAnalytics();refresh();});$('metric').addEventListener('change',plot);$('toggle').addEventListener('click',()=>action(`/api/simulation?running=${!state.running}`,state.running?'Simulation paused.':'Simulation resumed.'));$('fault').addEventListener('click',()=>action(`/api/equipment/${state.code}/fault?metric=${$('faultMetric').value}`,'Temporary fault injected. Review the alert center.'));
$('alertRows').addEventListener('click',e=>{const b=e.target.closest('.ack');if(b)action(`/api/alerts/${b.dataset.id}/acknowledge`,'Alert acknowledged. It remains active until the condition clears.');});$('filter').addEventListener('click',()=>{state.showHistory=!state.showHistory;$('filter').textContent=state.showHistory?'Show active':'Show history';refresh();});
$('export').addEventListener('click',()=>{if(!state.history.length)return;const rows=['recorded_at,temperature_c,voltage_v,vibration_mm_s,status',...state.history.map(r=>[r.recordedAt,r.temperature,r.voltage,r.vibration,r.status].join(','))];const url=URL.createObjectURL(new Blob([rows.join('\r\n')],{type:'text/csv;charset=utf-8'}));const a=document.createElement('a');a.href=url;a.download=`${state.code}-readings.csv`;a.click();setTimeout(()=>URL.revokeObjectURL(url),1000);});
window.addEventListener('resize',()=>{if(!window.Chart&&state.history.length)plot();});refresh();setInterval(refresh,5000);
