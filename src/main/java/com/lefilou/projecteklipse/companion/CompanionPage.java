package com.lefilou.projecteklipse.companion;

/**
 * Page web servie aux téléphones (iOS surtout, où une appli compagnon
 * installable n'est pas réaliste) : elle s'appaire avec le code affiché
 * en jeu, puis affiche les événements horreur en plein écran, avec
 * vibration quand le navigateur l'autorise.
 */
final class CompanionPage {
	static final String HTML = """
			<!DOCTYPE html>
			<html lang="fr"><head><meta charset="utf-8">
			<meta name="viewport" content="width=device-width, initial-scale=1">
			<title>PROJECT: EKLIPSE</title>
			<style>
			body{background:#0c0a04;color:#e8d98a;font-family:monospace;text-align:center;
			margin:0;padding:2em 1em;transition:background .1s}
			h1{letter-spacing:.3em} input{font-size:1.4em;text-align:center;background:#1a1608;
			color:#e8d98a;border:1px solid #e8d98a;padding:.4em;width:8em}
			button{font-size:1.1em;background:#e8d98a;border:0;padding:.5em 1.2em;margin-top:1em}
			#msg{font-size:2em;margin-top:1.5em;min-height:2em}
			.scream{background:#000!important;color:#fff!important}
			</style></head><body>
			<h1>PROJECT: EKLIPSE</h1>
			<p>Entre le code d'appairage affiché en jeu :</p>
			<input id="code" inputmode="numeric" maxlength="6" placeholder="000000">
			<br><button onclick="pair()">S'appairer</button>
			<div id="msg"></div>
			<script>
			let since=0, code='';
			function pair(){code=document.getElementById('code').value;
			  document.getElementById('msg').textContent='Appairé. Il sait que tu es là.';
			  setInterval(poll,700);}
			async function poll(){
			  try{const r=await fetch('/events?code='+code+'&since='+since);
			  const d=await r.json(); since=d.last;
			  for(const e of d.events){show(e);}}catch(err){}
			}
			function show(e){
			  const m=document.getElementById('msg'); m.textContent=e.message;
			  if(e.type==='screamer'){document.body.classList.add('scream');
			    if(navigator.vibrate)navigator.vibrate([300,100,300,100,600]);
			    setTimeout(()=>document.body.classList.remove('scream'),2500);}
			  if(e.type==='message'&&navigator.vibrate)navigator.vibrate(200);
			}
			</script></body></html>
			""";

	private CompanionPage() {
	}
}
