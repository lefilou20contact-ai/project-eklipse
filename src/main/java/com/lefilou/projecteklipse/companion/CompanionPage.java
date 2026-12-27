package com.lefilou.projecteklipse.companion;

/**
 * Page web servie aux téléphones (iOS surtout, où une appli compagnon
 * installable n'est pas réaliste) : elle s'appaire avec le code affiché
 * en jeu, puis affiche les événements horreur en plein écran, avec
 * vibration et son quand le navigateur l'autorise, et garde l'écran
 * allumé (Wake Lock) pendant la session. Aucune donnée ne quitte le
 * réseau local : la page ne parle qu'au mod qui la sert.
 */
final class CompanionPage {
	static final String HTML = """
			<!DOCTYPE html>
			<html lang="fr"><head><meta charset="utf-8">
			<meta name="viewport" content="width=device-width, initial-scale=1">
			<title>PROJECT: EKLIPSE</title>
			<style>
			body{background:#0c0a04;color:#e8d98a;font-family:monospace;text-align:center;
			margin:0;padding:2em 1em;transition:background .08s}
			h1{letter-spacing:.3em} input{font-size:1.4em;text-align:center;background:#1a1608;
			color:#e8d98a;border:1px solid #e8d98a;padding:.4em;width:8em}
			button{font-size:1.1em;background:#e8d98a;border:0;padding:.5em 1.2em;margin:.6em .3em}
			#msg{font-size:2em;margin-top:1.5em;min-height:2em;word-break:break-word}
			#status{opacity:.65;font-size:.9em;margin-top:2em}
			.scream{background:#000!important;color:#fff!important}
			.flash{background:#fff!important;color:#000!important}
			</style></head><body>
			<h1>PROJECT: EKLIPSE</h1>
			<p>Entre le code d'appairage affiché en jeu :</p>
			<input id="code" inputmode="numeric" maxlength="6" placeholder="000000">
			<br><button onclick="pair()">S'appairer</button>
			<button onclick="goFullscreen()">Plein écran</button>
			<div id="msg"></div>
			<div id="status">En attente d'appairage.</div>
			<script>
			let since=0, code='', timer=null, audio=null;
			function goFullscreen(){
			  if(document.documentElement.requestFullscreen)
			    document.documentElement.requestFullscreen().catch(()=>{});
			}
			async function keepAwake(){
			  try{ if(navigator.wakeLock) await navigator.wakeLock.request('screen'); }catch(e){}
			}
			function pair(){
			  code=document.getElementById('code').value.trim();
			  if(code.length!==6){setStatus('Code à 6 chiffres requis.');return;}
			  try{ audio=new (window.AudioContext||window.webkitAudioContext)(); }catch(e){}
			  keepAwake(); goFullscreen();
			  document.getElementById('msg').textContent='Appairé. Il sait que tu es là.';
			  setStatus('Connecté. Écran gardé allumé si le navigateur l autorise.');
			  if(timer) clearInterval(timer);
			  timer=setInterval(poll,700); poll();
			}
			function setStatus(s){document.getElementById('status').textContent=s;}
			async function poll(){
			  try{
			    const r=await fetch('/events?code='+encodeURIComponent(code)+'&since='+since);
			    if(r.status===403){setStatus('Code invalide. Vérifie le code affiché en jeu.');return;}
			    const d=await r.json(); since=d.last;
			    for(const e of d.events){show(e);}
			  }catch(err){ setStatus('Connexion perdue, nouvel essai…'); }
			}
			function sting(){
			  if(!audio) return;
			  const t=audio.currentTime;
			  [1568,1109,233].forEach((f,i)=>{
			    const o=audio.createOscillator(), g=audio.createGain();
			    o.type='sine'; o.frequency.value=f;
			    g.gain.setValueAtTime(i===2?0.30:0.18,t);
			    g.gain.exponentialRampToValueAtTime(0.001,t+1.1);
			    o.connect(g).connect(audio.destination); o.start(t); o.stop(t+1.15);
			  });
			}
			function show(e){
			  const m=document.getElementById('msg'); m.textContent=e.message;
			  if(e.type==='screamer'){
			    sting();
			    if(navigator.vibrate)navigator.vibrate([300,100,300,100,600]);
			    let n=0;
			    const flash=setInterval(()=>{
			      document.body.classList.toggle('flash', n%2===0);
			      document.body.classList.add('scream');
			      if(++n>=6){clearInterval(flash);
			        document.body.classList.remove('flash');
			        setTimeout(()=>document.body.classList.remove('scream'),1800);}
			    },180);
			  }
			  if(e.type==='message'&&navigator.vibrate)navigator.vibrate(200);
			  if(e.type==='vibrate'&&navigator.vibrate)navigator.vibrate([120,80,120,80,300]);
			  if(e.type==='flash'||e.type==='glitch'){
			    if(navigator.vibrate)navigator.vibrate([200,80,200]);
			    let n=0;
			    const fl=setInterval(()=>{
			      document.body.classList.toggle('flash', n%2===0);
			      if(++n>=4){clearInterval(fl);document.body.classList.remove('flash');}
			    },180);
			  }
			  if(e.type==='phase')setStatus('Phase : '+e.message);
			if(e.type==='context'){
			  if(navigator.vibrate)navigator.vibrate(200);
			  setTimeout(()=>{m.textContent=e.message; sting();},300);
			}
			if(e.type==='delayed'){
			  setTimeout(()=>{
			    m.textContent=e.message;
			    if(navigator.vibrate)navigator.vibrate([200,80,200]);
			    sting();
			  },45000);
			}
			}
			</script></body></html>
			""";

	private CompanionPage() {
	}
}
