package com.example.armariovirtual.adapter

import com.example.armariovirtual.R
import com.example.armariovirtual.model.Roupa
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.carregarImagem

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.TextView
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView


class RoupaAdapter(
    private val dono: LifecycleOwner,
    private val aoClicar: (Roupa) -> Unit,
    private val aoExcluir: (Roupa) -> Unit
) : ListAdapter<Roupa, RoupaAdapter.RoupaViewHolder>(Diferenca) {

    class RoupaViewHolder(view: View) : RecyclerView.ViewHolder(view) {
        val imagem: ImageView = view.findViewById(R.id.imagemItem)
        val nome: TextView = view.findViewById(R.id.nomeItem)
        val cor: TextView = view.findViewById(R.id.corItem)
        val estilo: TextView = view.findViewById(R.id.estiloItem)
        val excluir: Button = view.findViewById(R.id.btnExcluirItem)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoupaViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_roupa, parent, false)

        return RoupaViewHolder(view)
    }

    override fun onBindViewHolder(holder: RoupaViewHolder, position: Int) {
        val roupa = getItem(position)
        val contexto = holder.itemView.context

        holder.nome.text = Tipo.CATEGORIA.rotulo(contexto, roupa.nome)
        holder.cor.text = contexto.getString(
            R.string.item_color, Tipo.COR.rotulo(contexto, roupa.cor)
        )
        holder.estilo.text = contexto.getString(
            R.string.item_style, Tipo.ESTILO.rotulo(contexto, roupa.estilo)
        )

        holder.imagem.carregarImagem(dono, roupa.caminhoImagem, 180, 170)

        holder.itemView.setOnClickListener { aoClicar(roupa) }
        holder.excluir.setOnClickListener { aoExcluir(roupa) }
    }

    private object Diferenca : DiffUtil.ItemCallback<Roupa>() {
        override fun areItemsTheSame(antigo: Roupa, novo: Roupa) = antigo.id == novo.id
        override fun areContentsTheSame(antigo: Roupa, novo: Roupa) = antigo == novo
    }
}
