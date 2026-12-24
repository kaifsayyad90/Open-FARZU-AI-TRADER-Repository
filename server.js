import express from "express";
import cors from "cors";

const app = express();
app.use(cors());
app.use(express.json());

const BASE = "https://trade.mudrex.com/fapi/v1/price/kline";
const allowed = new Set(["BTC/USDT","ETH/USDT","SOL/USDT","XRP/USDT","DOGE/USDT"]);
const intervals = new Set(["5t","15t"]);

function ema(values, period) {
  const k = 2 / (period + 1);
  let v = values[0];
  for (let i=1;i<values.length;i++) v = values[i]*k + v*(1-k);
  return v;
}
function rsi(values, period=14) {
  let gains=0, losses=0;
  for(let i=values.length-period;i<values.length;i++){
    const d=values[i]-values[i-1]; if(d>0) gains+=d; else losses-=d;
  }
  if(losses===0) return 100;
  return 100 - 100/(1 + (gains/period)/(losses/period));
}
function atr(candles, period=14) {
  const tr=[];
  for(let i=candles.length-period;i<candles.length;i++){
    const c=candles[i], p=candles[i-1];
    tr.push(Math.max(c.h-c.l,Math.abs(c.h-p.c),Math.abs(c.l-p.c)));
  }
  return tr.reduce((a,b)=>a+b,0)/tr.length;
}

app.get("/health", (_req,res)=>res.json({ok:true, app:"FARZU AI TRADER", liveOrdersEnabled:false}));

app.get("/signal", async (req,res)=>{
  try {
    const symbol=String(req.query.symbol||"BTC/USDT").toUpperCase();
    const interval=String(req.query.interval||"5t");
    if(!allowed.has(symbol) || !intervals.has(interval)) return res.status(400).json({error:"Unsupported symbol or interval"});
    const end=Math.floor(Date.now()/1000), start=end-60*60*24*4;
    const url=new URL(BASE);
    url.searchParams.set("assets",symbol);
    url.searchParams.set("aggregation",interval);
    url.searchParams.set("start_time",String(start));
    url.searchParams.set("end_time",String(end));
    const response=await fetch(url);
    if(!response.ok) throw new Error(`Mudrex market data HTTP ${response.status}`);
    const json=await response.json();
    const rows=json[symbol.toLowerCase()];
    if(!Array.isArray(rows) || rows.length<60) throw new Error("Insufficient candle data");
    // Each candle: [open time, open, high, low, close, volume]
    const c=rows.slice(0,-1).map(x=>({t:+x[0],o:+x[1],h:+x[2],l:+x[3],c:+x[4],v:+x[5]}));
    const closes=c.map(x=>x.c), last=c.at(-1);
    const e9=ema(closes.slice(-70),9), e21=ema(closes.slice(-90),21), e50=ema(closes.slice(-110),50);
    const momentum=rsi(closes), volAvg=c.slice(-21,-1).reduce((s,x)=>s+x.v,0)/20;
    const volumeConfirmed=last.v>volAvg, a=atr(c);
    const isLong=e9>e21 && e21>e50 && last.c>e9 && momentum>=52 && momentum<=68 && volumeConfirmed;
    const isShort=e9<e21 && e21<e50 && last.c<e9 && momentum>=32 && momentum<=48 && volumeConfirmed;
    const signal=isLong?"LONG":isShort?"SHORT":"WAIT";
    const sl=signal==="LONG"?last.c-1.2*a:signal==="SHORT"?last.c+1.2*a:null;
    const tp=signal==="LONG"?last.c+1.8*a:signal==="SHORT"?last.c-1.8*a:null;
    res.json({
      symbol, interval, signal,
      reason: signal==="WAIT"?"Trend, momentum and volume filters are not all aligned.": "Trend, momentum and volume filters aligned; verify fees, liquidity and Mudrex contract before acting.",
      entryReference:last.c, stopLoss:sl, takeProfit:tp, rsi:momentum,
      volumeConfirmed, updatedAt:new Date(last.t*1000).toISOString(),
      riskSettings:{capitalINR:1000,maxPlannedRiskINR:20,maxLeverage:10},
      execution:{enabled:false, message:"Live order route is intentionally locked in this starter."}
    });
  } catch(e) { res.status(502).json({error:e.message, signal:"WAIT"}); }
});

// No live order endpoint is exposed. Mudrex has no sandbox; authenticated orders are real.
app.post("/orders/confirm", (_req,res)=>res.status(423).json({
  error:"LIVE_TRADING_LOCKED",
  message:"Live trading is not configured. Complete backend security, contract sizing, leverage verification and explicit production approval first. No order was sent."
}));

const port=process.env.PORT||8080;
app.listen(port,()=>console.log(`FARZU AI TRADER backend listening on ${port}; live orders disabled`));
