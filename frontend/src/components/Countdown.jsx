import { useEffect, useState } from 'react'

// Shows the time left until targetTime, updating every second.  Example output: "2d 03:15:09"
export default function Countdown({ targetTime }) {
  const [now, setNow] = useState(Date.now())

  useEffect(() => {
    // run every 1 second
    const timerId = setInterval(() => setNow(Date.now()), 1000)
    // cleanup: stop the timer when the component is removed (otherwise it keeps running forever)
    return () => clearInterval(timerId)
  }, [])

  const diff = new Date(targetTime).getTime() - now
  if (diff <= 0) {
    return <span>00:00:00</span>
  }

  const days = Math.floor(diff / (1000 * 60 * 60 * 24))
  const hours = Math.floor((diff / (1000 * 60 * 60)) % 24)
  const minutes = Math.floor((diff / (1000 * 60)) % 60)
  const seconds = Math.floor((diff / 1000) % 60)
  const pad = (n) => String(n).padStart(2, '0')

  return (
    <span>
      {days > 0 && `${days}d `}
      {pad(hours)}:{pad(minutes)}:{pad(seconds)}
    </span>
  )
}
