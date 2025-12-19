package com.example.baseproject.activities

import android.view.View
import android.widget.RadioGroup
import com.example.baseproject.R
import com.example.baseproject.bases.BaseActivity
import com.example.baseproject.databinding.ActivityMainBinding
import com.example.baseproject.temp.AnimatedTranslationUpdater
import com.example.baseproject.temp.SensorTranslationUpdater

class MainActivity : BaseActivity<ActivityMainBinding>(ActivityMainBinding::inflate) {

    private var translationUpdater: SensorTranslationUpdater? = null

    override fun initData() {

    }

    override fun initView() {
        translationUpdater = SensorTranslationUpdater(this)

    }

    override fun initActionView() {
        binding.updaterGroup.setOnCheckedChangeListener(object :
            RadioGroup.OnCheckedChangeListener {
            override fun onCheckedChanged(group: RadioGroup, checkedId: Int) {
                if (checkedId == R.id.updater_sensor_button) {
                    binding.parallax.setTranslationUpdater(translationUpdater)
                } else if (checkedId == R.id.updater_auto_button) {
                    binding.parallax.setTranslationUpdater(AnimatedTranslationUpdater(0.5f))
                }
            }

        })

        binding.updaterGroup.check(R.id.updater_sensor_button)

        binding.parallax.setOnClickListener(object : View.OnClickListener {
            override fun onClick(v: View?) {
                translationUpdater?.reset()
            }

        })

    }

    override fun onResume() {
        super.onResume()
        translationUpdater?.registerSensorManager()
    }

    override fun onPause() {
        super.onPause()
        translationUpdater?.unregisterSensorManager()
    }

}