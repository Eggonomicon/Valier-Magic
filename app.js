
(function(){var q=document.getElementById('q'),hits=document.getElementById('hits');if(!q)return;
q.addEventListener('input',function(){var s=q.value.toLowerCase().trim();hits.innerHTML='';
if(s.length<2){hits.style.display='none';return}var n=0;
for(var i=0;i<SEARCH.length&&n<12;i++){var e=SEARCH[i];if(e.t.toLowerCase().indexOf(s)>=0||e.k.indexOf(s)>=0){
var a=document.createElement('a');a.href=ROOT+e.u;a.textContent=e.t+(e.g?' \u2014 '+e.g:'');hits.appendChild(a);n++}}
hits.style.display=n?'block':'none'});})();
