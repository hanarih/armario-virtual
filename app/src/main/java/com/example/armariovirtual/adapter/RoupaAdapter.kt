package com.example.armariovirtual.adapter

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.lifecycle.LifecycleOwner
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.armariovirtual.R
import com.example.armariovirtual.databinding.ItemRoupaBinding
import com.example.armariovirtual.model.Roupa
import com.example.armariovirtual.model.Tipo
import com.example.armariovirtual.util.carregarImagem


class RoupaAdapter(
    private val dono: LifecycleOwner,
    private val aoClicar: (Roupa) -> Unit,
    private val aoExcluir: (Roupa) -> Unit
) : ListAdapter<Roupa, RoupaAdapter.RoupaViewHolder>(Diferenca) {

    class RoupaViewHolder(val binding: ItemRoupaBinding) : RecyclerView.ViewHolder(binding.root)

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RoupaViewHolder {
        val binding = ItemRoupaBinding.inflate(LayoutInflater.from(parent.context), parent, false)

        return RoupaViewHolder(binding)
    }

    override fun onBindViewHolder(holder: RoupaViewHolder, position: Int) {
        val roupa = getItem(position)
        val binding = holder.binding
        val contexto = binding.root.context

        binding.nomeItem.text = Tipo.CATEGORIA.rotulo(contexto, roupa.nome)
        binding.corItem.text = contexto.getString(
            R.string.item_color, Tipo.COR.rotulo(contexto, roupa.cor)
        )
        binding.estiloItem.text = contexto.getString(
            R.string.item_style, Tipo.ESTILO.rotulo(contexto, roupa.estilo)
        )

        binding.imagemItem.carregarImagem(dono, roupa.caminhoImagem, 180, 170)

        binding.root.setOnClickListener { aoClicar(roupa) }
        binding.btnExcluirItem.setOnClickListener { aoExcluir(roupa) }
    }

    private object Diferenca : DiffUtil.ItemCallback<Roupa>() {
        override fun areItemsTheSame(antigo: Roupa, novo: Roupa) = antigo.id == novo.id
        override fun areContentsTheSame(antigo: Roupa, novo: Roupa) = antigo == novo
    }
}
