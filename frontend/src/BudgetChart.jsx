import { BarChart, Bar, ResponsiveContainer, XAxis, Tooltip } from 'recharts'
import { money } from './common'
export default function BudgetChart({ budget }) {
  return (
    <ResponsiveContainer width="100%" height={120}>
      <BarChart data={budget.categories}>
        <XAxis
          dataKey="category"
          tick={{ fontSize: 11 }}
          tickLine={false}
          axisLine={false}
          interval={0}
          tickFormatter={(s) => (s === 'Transport' ? 'Transit' : s)}
        />
        <Tooltip formatter={money} cursor={false} />
        <Bar dataKey="planned" fill="#0961e8" radius={[4, 4, 0, 0]} isAnimationActive={false} />
        <Bar dataKey="actual" fill="#029f91" radius={[4, 4, 0, 0]} isAnimationActive={false} />
      </BarChart>
    </ResponsiveContainer>
  )
}
