const say = text => console.log('SAYS ' + text)
try {
  say(await (await fetch('/api/sum/3?name=A%20B')).text())
  const order = { name: 'table', places: [[1, 2], [], [3]], parts: null }
  say(await (await fetch('/api/order', { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(order) })).text())
  say((await fetch('/api/nothing')).status)
  const socket = new WebSocket(`ws://${location.host}/live`)
  let first = true
  socket.onmessage = m => {
    say(m.data)
    if (first) {
      first = false
      socket.send('10')
    } else {
      say('done')
    }
  }
} catch (e) {
  say('failed ' + e)
  say('done')
}
